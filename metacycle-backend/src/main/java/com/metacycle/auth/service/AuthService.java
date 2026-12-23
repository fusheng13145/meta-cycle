package com.metacycle.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.metacycle.auth.dto.AuthResponse;
import com.metacycle.auth.dto.LoginRequest;
import com.metacycle.auth.dto.RegisterRequest;
import com.metacycle.auth.dto.UserProfileResponse;
import com.metacycle.common.exception.BizException;
import com.metacycle.common.exception.ErrorCode;
import com.metacycle.security.JwtTokenProvider;
import com.metacycle.user.entity.AccountStatus;
import com.metacycle.user.entity.IdentityStatus;
import com.metacycle.user.entity.SysUser;
import com.metacycle.user.entity.UserRole;
import com.metacycle.user.mapper.SysUserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;

    public AuthService(SysUserMapper userMapper,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtTokenProvider tokenProvider) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tokenProvider = tokenProvider;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String studentNo = request.studentNo().trim();
        Long count = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getStudentNo, studentNo));
        if (count > 0) {
            throw new BizException(ErrorCode.STUDENT_NO_EXISTS);
        }

        LocalDateTime now = LocalDateTime.now();
        SysUser user = new SysUser();
        user.setStudentNo(studentNo);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setNickname(normalizeNickname(request.nickname(), studentNo));
        user.setCampus(normalizeNullable(request.campus()));
        user.setCredentialUrl(normalizeNullable(request.credentialUrl()));
        user.setIdentityStatus(IdentityStatus.PENDING);
        user.setRole(UserRole.STUDENT);
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setCreditScore(100);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ErrorCode.STUDENT_NO_EXISTS);
        }
        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        String studentNo = request.studentNo().trim();
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(studentNo, request.password()));
        } catch (AuthenticationException ex) {
            throw new BizException(ErrorCode.INVALID_CREDENTIALS);
        }

        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getStudentNo, studentNo));
        if (user == null || user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BizException(ErrorCode.INVALID_CREDENTIALS);
        }
        user.setLastLoginAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return buildAuthResponse(user);
    }

    public UserProfileResponse currentProfile(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return UserProfileResponse.from(user);
    }

    private AuthResponse buildAuthResponse(SysUser user) {
        return new AuthResponse(
                tokenProvider.createToken(user.getId(), user.getStudentNo(), user.getRole().name()),
                "Bearer",
                tokenProvider.expiresInSeconds(),
                UserProfileResponse.from(user));
    }

    private String normalizeNickname(String nickname, String studentNo) {
        String value = normalizeNullable(nickname);
        if (value != null) {
            return value;
        }
        return "同学" + studentNo.substring(studentNo.length() - Math.min(4, studentNo.length()));
    }

    private String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
