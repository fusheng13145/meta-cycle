package com.metacycle.auth.dto;

import com.metacycle.user.entity.AccountStatus;
import com.metacycle.user.entity.IdentityStatus;
import com.metacycle.user.entity.SysUser;
import com.metacycle.user.entity.UserRole;

import java.time.LocalDateTime;

public record UserProfileResponse(
        Long id,
        String studentNo,
        String nickname,
        String avatarUrl,
        String phone,
        String campus,
        String commonLocation,
        String credentialUrl,
        String identityReviewNote,
        IdentityStatus identityStatus,
        UserRole role,
        AccountStatus accountStatus,
        Integer creditScore,
        LocalDateTime createdAt
) {
    public static UserProfileResponse from(SysUser user) {
        return new UserProfileResponse(
                user.getId(),
                user.getStudentNo(),
                user.getNickname(),
                user.getAvatarUrl(),
                user.getPhone(),
                user.getCampus(),
                user.getCommonLocation(),
                user.getCredentialUrl(),
                user.getIdentityReviewNote(),
                user.getIdentityStatus(),
                user.getRole(),
                user.getAccountStatus(),
                user.getCreditScore(),
                user.getCreatedAt()
        );
    }
}
