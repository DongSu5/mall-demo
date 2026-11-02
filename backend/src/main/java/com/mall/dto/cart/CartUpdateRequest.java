package com.mall.dto.cart;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record CartUpdateRequest(
        @Min(value = 1, message = "购买数量至少为 1")
        Integer quantity,

        @Min(value = 0, message = "选中状态只能为 0 或 1")
        @Max(value = 1, message = "选中状态只能为 0 或 1")
        Integer checked
) {
}
