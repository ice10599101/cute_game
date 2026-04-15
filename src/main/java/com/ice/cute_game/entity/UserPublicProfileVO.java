package com.ice.cute_game.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户公开资料视图对象（供他人查看）
 * 根据隐私设置过滤后的安全数据
 */
@Data
public class UserPublicProfileVO {

    /* ===== 基本信息（始终公开） ===== */
    private Long id;
    private String nickname;
    private String username;
    private String avatar;
    private Integer gender;
    private LocalDateTime createdAt;

    /* ===== 可控可见的字段 ===== */
    private LocalDate birthday;
    private String email;
    private String phone;
    private String region;
    private String job;
    private String signature;

    /* ===== 统计数据 ===== */
    private Integer coins;
    private Integer signInDays;
    private Integer followingCount;
    private Integer followerCount;
    private Integer postCount;
}
