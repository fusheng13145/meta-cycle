package com.metacycle.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "学号不能为空")
        @Pattern(regexp = "^\\d{6,20}$", message = "学号须为 6-20 位数字")
        String studentNo,

        @NotBlank(message = "密码不能为空")
        @Size(min = 8, max = 64, message = "密码长度须为 8-64 位")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "密码须同时包含字母和数字")
        String password,

        @Size(max = 40, message = "昵称不能超过 40 个字符")
        String nickname,

        @Size(max = 64, message = "校区名称不能超过 64 个字符")
        String campus,

        @Size(max = 500, message = "凭证地址过长")
        String credentialUrl
) {
}
