package com.mall.dto.admin;

import jakarta.validation.constraints.Size;

public record MerchantAuditRequest(
        @Size(max = 255, message = "驳回原因最长 255 个字符")
        String reason
) {
}
