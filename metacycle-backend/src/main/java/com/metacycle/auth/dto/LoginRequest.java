package com.metacycle.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "学号不能为空")
        @Pattern(regexp = "^\\d{6,20}$", message = "学号格式不正确")
        String studentNo,

        @NotBlank(message = "密码不能为空")
        @Size(max = 64, message = "密码长度不合法")
        String password
) {
}
