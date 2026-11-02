package com.mall.vo;

import com.mall.entity.Category;

public record CategoryVO(
        Long id,
        Long parentId,
        String name,
        String icon,
        Integer sort,
        Integer status
) {

    public static CategoryVO from(Category category) {
        return new CategoryVO(
                category.getId(),
                category.getParentId(),
                category.getName(),
                category.getIcon(),
                category.getSort(),
                category.getStatus()
        );
    }
}
