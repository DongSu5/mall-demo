package com.mall.event;

/**
 * 订单支付成功事件。在支付事务提交后发布，由异步监听器完成旁路处理（如累计销量）。
 */
public record OrderPaidEvent(Long orderId) {
}
