package com.mall.dto.category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategorySaveRequest(
        Long parentId,
        @NotBlank(message = "分类名称不能为空")
        @Size(max = 50, message = "分类名称最长 50 个字符")
        String name,
        String icon,
        Integer sort,
        Integer status
) {
}
