package com.mall.service;

import com.mall.common.PageResult;
import com.mall.dto.order.CreateOrderRequest;
import com.mall.vo.OrderVO;
import com.mall.vo.PayResultVO;

import java.util.List;

public interface OrderService {

    /** 从购物车下单，按商家拆成多笔订单 */
    List<OrderVO> create(Long userId, CreateOrderRequest request);

    /** 模拟支付 */
    PayResultVO pay(Long userId, Long orderId, boolean mockSuccess);

    void cancel(Long userId, Long orderId);

    void confirm(Long userId, Long orderId);

    PageResult<OrderVO> buyerList(Long userId, String status, long current, long size);

    OrderVO buyerDetail(Long userId, Long orderId);

    PageResult<OrderVO> merchantList(Long storeId, String status, long current, long size);

    void ship(Long storeId, Long orderId);

    PageResult<OrderVO> adminList(String status, long current, long size);
}
