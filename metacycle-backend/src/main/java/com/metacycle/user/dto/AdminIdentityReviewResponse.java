package com.metacycle.user.dto;

import com.metacycle.user.entity.IdentityStatus;
import com.metacycle.user.entity.SysUser;

import java.time.LocalDateTime;

public record AdminIdentityReviewResponse(
        Long id,
        String studentNo,
        String nickname,
        String campus,
        String credentialUrl,
        IdentityStatus identityStatus,
        String identityReviewNote,
        LocalDateTime createdAt
) {
    public static AdminIdentityReviewResponse from(SysUser user) {
        return new AdminIdentityReviewResponse(
                user.getId(), user.getStudentNo(), user.getNickname(), user.getCampus(),
                user.getCredentialUrl(), user.getIdentityStatus(), user.getIdentityReviewNote(), user.getCreatedAt());
    }
}
