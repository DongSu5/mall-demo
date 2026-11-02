package com.mall.vo;

import com.mall.entity.ProductSku;

import java.math.BigDecimal;

public record SkuVO(
        Long id,
        String specs,
        BigDecimal price,
        Integer stock,
        String image
) {

    public static SkuVO from(ProductSku sku) {
        return new SkuVO(sku.getId(), sku.getSpecs(), sku.getPrice(), sku.getStock(), sku.getImage());
    }
}
