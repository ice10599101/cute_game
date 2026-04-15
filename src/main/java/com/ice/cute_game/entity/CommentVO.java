package com.ice.cute_game.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CommentVO {
    private Long id;
    private String content;
    private LocalDateTime createdAt;

    // 评论者信息
    private String nickname;
    private String avatar;
    private String job;
}