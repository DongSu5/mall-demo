package com.mall.service.support;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 订单号：毫秒时间戳 + 4 位序列，单机内足够避免重复。
 */
public final class OrderNoGenerator {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    private OrderNoGenerator() {
    }

    public static String next() {
        return LocalDateTime.now().format(FORMAT)
                + String.format("%04d", Math.floorMod(SEQUENCE.getAndIncrement(), 10000));
    }
}
