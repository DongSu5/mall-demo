package com.mall.dto.product;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ProductStatusRequest(
        @NotBlank(message = "状态不能为空")
        @Pattern(regexp = "DRAFT|ON_SALE|OFF_SALE", message = "非法商品状态")
        String status
) {
}
