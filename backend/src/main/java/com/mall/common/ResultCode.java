package com.mall.common;

import lombok.Getter;

/**
 * 统一业务状态码。
 * 200 表示成功；4xx 为通用客户端错误；5xx 为服务端错误；1xxx 起为业务错误。
 */
@Getter
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "没有操作权限"),
    NOT_FOUND(404, "资源不存在"),
    ERROR(500, "服务器内部错误"),

    // 用户 / 认证
    USERNAME_EXISTS(1001, "用户名已存在"),
    LOGIN_FAILED(1002, "用户名或密码错误"),
    ACCOUNT_DISABLED(1003, "账号已被禁用"),
    USER_NOT_FOUND(1004, "用户不存在"),

    // 商家 / 店铺
    STORE_NOT_FOUND(2001, "店铺不存在"),
    STORE_NOT_APPROVED(2002, "店铺尚未审核通过"),
    STORE_ALREADY_EXISTS(2003, "你已提交过开店申请"),
    STORE_BANNED(2004, "店铺已被封禁"),

    // 商品
    PRODUCT_NOT_FOUND(3001, "商品不存在"),
    PRODUCT_NOT_ON_SALE(3002, "商品已下架"),
    SKU_NOT_FOUND(3003, "商品规格不存在"),
    STOCK_NOT_ENOUGH(3004, "库存不足"),
    CATEGORY_NOT_FOUND(3005, "分类不存在"),

    // 购物车 / 订单 / 支付
    CART_EMPTY(4001, "购物车为空"),
    CART_ITEM_NOT_FOUND(4002, "购物车条目不存在"),
    ORDER_NOT_FOUND(4003, "订单不存在"),
    ORDER_STATUS_ILLEGAL(4004, "当前订单状态不允许该操作"),
    PAYMENT_FAILED(4005, "支付失败");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
