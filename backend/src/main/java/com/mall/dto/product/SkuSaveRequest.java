package com.mall.dto.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record SkuSaveRequest(
        /** 规格 JSON，如 {"颜色":"红","尺码":"L"}；无规格传 "{}" 或空 */
        String specs,

        @NotNull(message = "SKU 价格不能为空")
        @DecimalMin(value = "0.01", message = "SKU 价格必须大于 0")
        BigDecimal price,

        @NotNull(message = "SKU 库存不能为空")
        @Min(value = 0, message = "SKU 库存不能为负数")
        Integer stock,

        String image
) {
}
