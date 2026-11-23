package com.mall.service.support;

/**
 * 基于 Snowflake 的分布式唯一 ID 生成器，用于订单号等多实例场景下的主键生成。
 *
 * <p>结构（64 位）：
 * <pre>
 *   1 bit 符号位（恒为 0）
 *  41 bit 时间戳（相对 {@link #EPOCH} 的毫秒数，约可用 69 年）
 *  10 bit workerId（0~1023，区分不同服务实例）
 *  12 bit 序列（同毫秒内自增，每毫秒最多 4096 个）
 * </pre>
 *
 * <p>线程安全：{@link #nextId()} 使用 synchronized，单实例内不会产生重复 ID；
 * 多实例通过不同的 workerId 保证全局唯一。
 *
 * <p>时钟回拨：检测到系统时间倒退时直接抛异常，宁可下单失败也不产出重复 ID，
 * 交由上层感知（生产环境通常配合 NTP 校时避免回拨）。
 */
public final class SnowflakeIdGenerator {

    /** 起始时间戳：2024-01-01 00:00:00 UTC */
    private static final long EPOCH = 1704067200000L;

    private static final long WORKER_ID_BITS = 10L;
    private static final long SEQUENCE_BITS = 12L;

    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);
    private static final long MAX_SEQUENCE = ~(-1L << SEQUENCE_BITS);

    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;
    private static final long TIMESTAMP_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;

    private final long workerId;
    private long sequence = 0L;
    private long lastTimestamp = -1L;

    public SnowflakeIdGenerator(long workerId) {
        if (workerId < 0 || workerId > MAX_WORKER_ID) {
            throw new IllegalArgumentException(
                    "workerId 必须在 [0, " + MAX_WORKER_ID + "] 之间，当前为 " + workerId);
        }
        this.workerId = workerId;
    }

    public synchronized long nextId() {
        long timestamp = System.currentTimeMillis();

        if (timestamp < lastTimestamp) {
            throw new IllegalStateException("检测到时钟回拨，拒绝生成 ID（当前 " + timestamp
                    + " < 上次 " + lastTimestamp + "）");
        }
        if (timestamp == lastTimestamp) {
            sequence = (sequence + 1) & MAX_SEQUENCE;
            if (sequence == 0) {
                timestamp = tilNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }
        lastTimestamp = timestamp;

        return ((timestamp - EPOCH) << TIMESTAMP_SHIFT)
                | (workerId << WORKER_ID_SHIFT)
                | sequence;
    }

    private long tilNextMillis(long lastTimestamp) {
        long timestamp = System.currentTimeMillis();
        while (timestamp <= lastTimestamp) {
            timestamp = System.currentTimeMillis();
        }
        return timestamp;
    }
}
