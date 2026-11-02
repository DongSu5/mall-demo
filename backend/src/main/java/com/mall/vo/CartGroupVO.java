package com.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 购物车按店铺分组展示。
 */
@Data
@AllArgsConstructor
public class CartGroupVO {

    private Long storeId;
    private String storeName;
    private List<CartItemVO> items;
}
