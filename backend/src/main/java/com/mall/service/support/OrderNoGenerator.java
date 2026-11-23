package com.mall.service.support;

/**
 * 订单号：基于 Snowflake 生成全局唯一 ID。
 *
 * <p>单机部署无需配置；多实例部署时，为每个实例指定不同的 workerId（0~1023），
 * 避免不同实例生成重复订单号。可通过系统属性 {@code -Dsnowflake.workerId=N}
 * 或环境变量 {@code SNOWFLAKE_WORKER_ID=N} 指定，默认 1。
 */
public final class OrderNoGenerator {

    private static final SnowflakeIdGenerator ID_GENERATOR = new SnowflakeIdGenerator(loadWorkerId());

    private OrderNoGenerator() {
    }

    public static String next() {
        return String.valueOf(ID_GENERATOR.nextId());
    }

    private static long loadWorkerId() {
        String raw = System.getProperty("snowflake.workerId");
        if (raw == null || raw.isBlank()) {
            raw = System.getenv("SNOWFLAKE_WORKER_ID");
        }
        if (raw == null || raw.isBlank()) {
            return 1L;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return 1L;
        }
    }
}
