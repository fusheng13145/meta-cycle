package com.metacycle.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String studentNo;
    private String passwordHash;
    private String nickname;
    private String avatarUrl;
    private String phone;
    private String campus;
    private String commonLocation;
    private String credentialUrl;
    private String identityReviewNote;
    private LocalDateTime identityReviewedAt;
    private Long identityReviewedBy;
    private IdentityStatus identityStatus;
    private UserRole role;
    private AccountStatus accountStatus;
    private Integer creditScore;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
