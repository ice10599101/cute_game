package com.ice.cute_game.entity;

import lombok.Data;

/**
 * 隐私设置更新请求体
 */
@Data
public class PrivacyUpdateDTO {

    private Integer showBirthday;
    private Integer showEmail;
    private Integer showPhone;
    private Integer showRegion;
    private Integer showJob;
    private Integer showSignature;
    private Integer showGameScore;
    private Integer showPosts;
    private Integer showAchievements;
    private Integer showBoard;
}
