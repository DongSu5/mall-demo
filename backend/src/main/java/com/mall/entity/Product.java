package com.mall.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("product")
public class Product extends BaseEntity {

    private Long storeId;
    private Long categoryId;
    private String name;
    private String subtitle;
    private String mainImage;
    private String detail;
    /** DRAFT / ON_SALE / OFF_SALE */
    private String status;
    /** PENDING / APPROVED / REJECTED */
    private String auditStatus;
    private Integer sales;
}
