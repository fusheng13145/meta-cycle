package com.metacycle.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "昵称不能为空")
        @Size(min = 1, max = 40, message = "昵称长度须为 1-40 个字符")
        String nickname,

        @Size(max = 500, message = "头像地址过长")
        @Pattern(regexp = "^$|^(/uploads/|https?://)\\S+$", message = "头像地址格式不正确")
        String avatarUrl,

        @Size(max = 20, message = "手机号格式不正确")
        @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "请输入有效的 11 位手机号")
        String phone,

        @Size(max = 64, message = "校区名称不能超过 64 个字符")
        String campus,

        @Size(max = 128, message = "常用地点不能超过 128 个字符")
        String commonLocation
) {
}
