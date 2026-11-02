package com.mall.vo;

import com.mall.constants.OrderStatus;
import com.mall.entity.Order;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderVO {

    private Long id;
    private String orderNo;
    private Long userId;
    private String buyerUsername;
    private Long storeId;
    private String storeName;
    private BigDecimal totalAmount;
    private String status;
    private String statusText;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private String remark;
    private LocalDateTime payTime;
    private LocalDateTime shipTime;
    private LocalDateTime receiveTime;
    private LocalDateTime cancelTime;
    private LocalDateTime createdAt;
    private List<OrderItemVO> items;
    private Integer itemCount;

    public static OrderVO from(Order order) {
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setStoreId(order.getStoreId());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setStatus(order.getStatus());
        vo.setStatusText(statusText(order.getStatus()));
        vo.setReceiverName(order.getReceiverName());
        vo.setReceiverPhone(order.getReceiverPhone());
        vo.setReceiverAddress(order.getReceiverAddress());
        vo.setRemark(order.getRemark());
        vo.setPayTime(order.getPayTime());
        vo.setShipTime(order.getShipTime());
        vo.setReceiveTime(order.getReceiveTime());
        vo.setCancelTime(order.getCancelTime());
        vo.setCreatedAt(order.getCreatedAt());
        return vo;
    }

    public static String statusText(String status) {
        return switch (status) {
            case OrderStatus.PENDING_PAYMENT -> "待支付";
            case OrderStatus.PENDING_SHIPMENT -> "待发货";
            case OrderStatus.PENDING_RECEIPT -> "待收货";
            case OrderStatus.COMPLETED -> "已完成";
            case OrderStatus.CANCELLED -> "已取消";
            default -> status;
        };
    }
}
