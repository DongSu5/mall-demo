package com.mall.dto.store;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StoreApplyRequest(
        @NotBlank(message = "店铺名称不能为空")
        @Size(min = 2, max = 50, message = "店铺名称长度需在 2-50 个字符之间")
        String name,

        String logo,

        @Size(max = 500, message = "店铺简介最长 500 个字符")
        String description
) {
}
