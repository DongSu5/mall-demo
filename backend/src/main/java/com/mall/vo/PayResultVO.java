package com.mall.vo;

/**
 * 模拟支付结果。支付失败是业务结果而不是系统异常，因此用返回值表达。
 */
public record PayResultVO(boolean success, String message, OrderVO order) {
}
