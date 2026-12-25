package com.metacycle.item.dto;

import com.metacycle.user.entity.IdentityStatus;
import com.metacycle.user.entity.SysUser;

public record SellerBriefResponse(
        Long id,
        String nickname,
        String avatarUrl,
        Integer creditScore,
        boolean identityVerified
) {
    public static SellerBriefResponse from(SysUser user) {
        return new SellerBriefResponse(
                user.getId(), user.getNickname(), user.getAvatarUrl(), user.getCreditScore(),
                user.getIdentityStatus() == IdentityStatus.VERIFIED);
    }
}
