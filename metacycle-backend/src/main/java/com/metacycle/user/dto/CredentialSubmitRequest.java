package com.metacycle.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CredentialSubmitRequest(
        @NotBlank(message = "请提供校园身份凭证")
        @Size(max = 500, message = "凭证地址过长")
        @Pattern(regexp = "^(/uploads/|https?://)\\S+$", message = "凭证须为本平台上传图片或有效 http(s) 链接")
        String credentialUrl
) {
}
