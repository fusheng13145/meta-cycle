package com.metacycle.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IdentityReviewRequest(
        @NotBlank(message = "审核意见不能为空")
        @Size(max = 500, message = "审核意见不能超过 500 个字符")
        String note
) {
}
