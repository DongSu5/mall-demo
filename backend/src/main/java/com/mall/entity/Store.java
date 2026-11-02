package com.mall.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("store")
public class Store extends BaseEntity {

    private Long userId;
    private String name;
    private String logo;
    private String description;
    /** PENDING / ACTIVE / REJECTED / BANNED */
    private String status;
    private String rejectReason;
}
