package com.ice.cute_game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户隐私设置实体
 */
@Data
@TableName("user_privacy")
public class UserPrivacy {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 是否公开生日 */
    private Integer showBirthday;

    /** 是否公开邮箱 */
    private Integer showEmail;

    /** 是否公开手机号 */
    private Integer showPhone;

    /** 是否公开地区 */
    private Integer showRegion;

    /** 是否公开职业 */
    private Integer showJob;

    /** 是否公开签名 */
    private Integer showSignature;

    /** 是否公开游戏战绩 */
    private Integer showGameScore;

    /** 是否公开动态 */
    private Integer showPosts;

    /** 是否公开成就 */
    private Integer showAchievements;

    /** 是否开放留言板 */
    private Integer showBoard;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
