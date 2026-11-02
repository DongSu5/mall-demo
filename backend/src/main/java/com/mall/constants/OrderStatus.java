package com.mall.constants;

/**
 * 订单状态：
 * 待支付 → 待发货 → 待收货 → 已完成
 * 待支付可取消 → 已取消
 */
public final class OrderStatus {

    /** 待支付 */
    public static final String PENDING_PAYMENT = "PENDING_PAYMENT";
    /** 待发货（已支付） */
    public static final String PENDING_SHIPMENT = "PENDING_SHIPMENT";
    /** 待收货（商家已发货） */
    public static final String PENDING_RECEIPT = "PENDING_RECEIPT";
    /** 已完成 */
    public static final String COMPLETED = "COMPLETED";
    /** 已取消 */
    public static final String CANCELLED = "CANCELLED";

    private OrderStatus() {
    }
}
