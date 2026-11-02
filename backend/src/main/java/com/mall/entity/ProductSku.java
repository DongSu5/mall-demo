package com.mall.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("product_sku")
public class ProductSku extends BaseEntity {

    private Long productId;
    /** 规格 JSON，如 {"颜色":"红","尺码":"L"}；无规格时为 "{}" */
    private String specs;
    private BigDecimal price;
    private Integer stock;
    private String image;
}
