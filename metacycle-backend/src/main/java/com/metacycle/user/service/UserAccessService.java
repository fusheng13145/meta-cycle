package com.metacycle.user.service;

import com.metacycle.common.exception.BizException;
import com.metacycle.common.exception.ErrorCode;
import com.metacycle.user.entity.AccountStatus;
import com.metacycle.user.entity.IdentityStatus;
import com.metacycle.user.entity.SysUser;
import com.metacycle.user.mapper.SysUserMapper;
import org.springframework.stereotype.Service;

@Service
public class UserAccessService {

    private final SysUserMapper userMapper;

    public UserAccessService(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public SysUser requireActiveUser(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null || user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return user;
    }

    public SysUser requireVerifiedActive(Long userId) {
        SysUser user = requireActiveUser(userId);
        if (user.getIdentityStatus() != IdentityStatus.VERIFIED) {
            throw new BizException(ErrorCode.IDENTITY_NOT_VERIFIED);
        }
        return user;
    }
}
