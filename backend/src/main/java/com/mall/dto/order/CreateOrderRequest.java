package com.mall.dto.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateOrderRequest(
        @NotBlank(message = "收货人不能为空")
        @Size(max = 50, message = "收货人最长 50 个字符")
        String receiverName,

        @NotBlank(message = "收货手机号不能为空")
        @Pattern(regexp = "^\\d{6,20}$", message = "手机号格式不正确")
        String receiverPhone,

        @NotBlank(message = "收货地址不能为空")
        @Size(max = 255, message = "收货地址最长 255 个字符")
        String receiverAddress,

        @Size(max = 255, message = "备注最长 255 个字符")
        String remark,

        /** 指定结算的购物车条目；为空则结算所有已勾选条目 */
        List<Long> cartItemIds
) {
}
