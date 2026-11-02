package com.mall.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cart_item")
public class CartItem extends BaseEntity {

    private Long userId;
    private Long productId;
    private Long skuId;
    private Long storeId;
    private Integer quantity;
    /** 1 选中, 0 未选中 */
    private Integer checked;
}
