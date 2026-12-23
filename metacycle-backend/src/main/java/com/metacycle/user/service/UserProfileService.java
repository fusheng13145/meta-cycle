package com.metacycle.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.metacycle.auth.dto.UserProfileResponse;
import com.metacycle.common.api.PageResponse;
import com.metacycle.common.exception.BizException;
import com.metacycle.common.exception.ErrorCode;
import com.metacycle.user.dto.AdminIdentityReviewResponse;
import com.metacycle.user.dto.UpdateProfileRequest;
import com.metacycle.user.entity.IdentityStatus;
import com.metacycle.user.entity.SysUser;
import com.metacycle.user.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserProfileService {

    private final SysUserMapper userMapper;
    private final UserAccessService accessService;

    public UserProfileService(SysUserMapper userMapper, UserAccessService accessService) {
        this.userMapper = userMapper;
        this.accessService = accessService;
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        accessService.requireActiveUser(userId);
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getNickname, request.nickname().trim())
                .set(SysUser::getAvatarUrl, normalizeNullable(request.avatarUrl()))
                .set(SysUser::getPhone, normalizeNullable(request.phone()))
                .set(SysUser::getCampus, normalizeNullable(request.campus()))
                .set(SysUser::getCommonLocation, normalizeNullable(request.commonLocation()))
                .set(SysUser::getUpdatedAt, LocalDateTime.now()));
        return UserProfileResponse.from(userMapper.selectById(userId));
    }

    @Transactional
    public UserProfileResponse submitCredential(Long userId, String credentialUrl) {
        SysUser user = accessService.requireActiveUser(userId);
        if (user.getIdentityStatus() == IdentityStatus.VERIFIED) {
            throw new BizException(ErrorCode.FORBIDDEN, "校园身份已认证，无需重复提交凭证");
        }
        int updated = userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .eq(SysUser::getIdentityStatus, user.getIdentityStatus())
                .set(SysUser::getCredentialUrl, credentialUrl.trim())
                .set(SysUser::getIdentityStatus, IdentityStatus.PENDING)
                .set(SysUser::getIdentityReviewNote, null)
                .set(SysUser::getIdentityReviewedAt, null)
                .set(SysUser::getIdentityReviewedBy, null)
                .set(SysUser::getUpdatedAt, LocalDateTime.now()));
        if (updated == 0) {
            throw new BizException(ErrorCode.RESOURCE_CONFLICT, "身份状态已变化，请刷新后重试");
        }
        return UserProfileResponse.from(userMapper.selectById(userId));
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminIdentityReviewResponse> listReviews(IdentityStatus status, int pageNum, int size) {
        LambdaQueryWrapper<SysUser> query = new LambdaQueryWrapper<>();
        if (status != null) {
            query.eq(SysUser::getIdentityStatus, status);
        }
        query.orderByAsc(SysUser::getIdentityStatus).orderByDesc(SysUser::getCreatedAt);
        Page<SysUser> page = userMapper.selectPage(new Page<>(pageNum, size), query);
        List<AdminIdentityReviewResponse> records = page.getRecords().stream()
                .map(AdminIdentityReviewResponse::from)
                .toList();
        return PageResponse.of(page, records);
    }

    @Transactional
    public AdminIdentityReviewResponse review(Long targetUserId, Long adminUserId, boolean approve, String note) {
        SysUser target = userMapper.selectById(targetUserId);
        if (target == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "用户不存在");
        }
        if (target.getIdentityStatus() != IdentityStatus.PENDING) {
            throw new BizException(ErrorCode.RESOURCE_CONFLICT, "仅待审核状态的申请可以处理");
        }
        if (approve && (target.getCredentialUrl() == null || target.getCredentialUrl().isBlank())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "该用户尚未提交身份凭证，不能通过审核");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, targetUserId)
                .eq(SysUser::getIdentityStatus, IdentityStatus.PENDING)
                .set(SysUser::getIdentityStatus, approve ? IdentityStatus.VERIFIED : IdentityStatus.REJECTED)
                .set(SysUser::getIdentityReviewNote, note.trim())
                .set(SysUser::getIdentityReviewedAt, now)
                .set(SysUser::getIdentityReviewedBy, adminUserId)
                .set(SysUser::getUpdatedAt, now));
        if (updated == 0) {
            throw new BizException(ErrorCode.RESOURCE_CONFLICT, "该申请已被其他管理员处理");
        }
        return AdminIdentityReviewResponse.from(userMapper.selectById(targetUserId));
    }

    private String normalizeNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
