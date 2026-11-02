package com.mall.dto.order;

/**
 * 模拟支付请求：success 为空时默认模拟支付成功。
 */
public record PayRequest(Boolean success) {
}
