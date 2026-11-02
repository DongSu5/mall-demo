package com.mall.service.support;

import com.mall.common.BusinessException;
import com.mall.common.ResultCode;
import com.mall.constants.OrderStatus;

import java.util.Map;
import java.util.Set;

/**
 * 订单状态机。集中定义合法的状态流转，避免业务代码里散落 if-else。
 *
 * 待支付 → 待发货（支付成功）
 * 待支付 → 已取消（用户取消）
 * 待发货 → 待收货（商家发货）
 * 待收货 → 已完成（用户确认收货）
 */
public final class OrderStatusMachine {

    private static final Map<String, Set<String>> TRANSITIONS = Map.of(
            OrderStatus.PENDING_PAYMENT, Set.of(OrderStatus.PENDING_SHIPMENT, OrderStatus.CANCELLED),
            OrderStatus.PENDING_SHIPMENT, Set.of(OrderStatus.PENDING_RECEIPT),
            OrderStatus.PENDING_RECEIPT, Set.of(OrderStatus.COMPLETED),
            OrderStatus.COMPLETED, Set.of(),
            OrderStatus.CANCELLED, Set.of()
    );

    private OrderStatusMachine() {
    }

    public static boolean canTransit(String from, String to) {
        return TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }

    public static void ensure(String from, String to) {
        if (!canTransit(from, to)) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ILLEGAL);
        }
    }
}
