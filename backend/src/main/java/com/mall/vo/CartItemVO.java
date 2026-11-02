package com.mall.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CartItemVO {

    private Long id;
    private Long productId;
    private Long skuId;
    private Long storeId;
    private String storeName;
    private String productName;
    private String productImage;
    private String specs;
    private BigDecimal price;
    private Integer stock;
    private Integer quantity;
    private Integer checked;
    /** 商品是否仍可购买（在售、店铺正常） */
    private Boolean available;
}
