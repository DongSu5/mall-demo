package com.mall.dto.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ProductSaveRequest(
        @NotNull(message = "请选择商品分类")
        Long categoryId,

        @NotBlank(message = "商品名称不能为空")
        @Size(max = 200, message = "商品名称最长 200 个字符")
        String name,

        @Size(max = 300, message = "副标题最长 300 个字符")
        String subtitle,

        String mainImage,

        String detail,

        /** DRAFT / ON_SALE / OFF_SALE，默认 DRAFT */
        String status,

        @NotEmpty(message = "至少需要一个 SKU")
        @Valid
        List<SkuSaveRequest> skus
) {
}
