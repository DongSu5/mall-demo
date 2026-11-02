package com.mall.common;

/**
 * 分页参数边界处理：current 最小 1，size 限制在 1-100。
 */
public final class PageParams {

    private PageParams() {
    }

    public static long current(long current) {
        return Math.max(current, 1);
    }

    public static long size(long size) {
        return Math.min(Math.max(size, 1), 100);
    }
}
