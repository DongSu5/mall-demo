package com.mall.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("category")
public class Category extends BaseEntity {

    /** 父分类 id，0 表示一级分类 */
    private Long parentId;
    private String name;
    private String icon;
    private Integer sort;
    /** 1 启用, 0 停用 */
    private Integer status;
}
