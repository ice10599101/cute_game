package com.ice.cute_game.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MentionVO {
    private Long id;
    private Long userId;
    private Long mentionedUserId;
    private Long postId;
    private Long commentId;
    private String type;
    private Boolean isRead;
    private LocalDateTime createdAt;
    private String mentionerName;
    private String mentionerAvatar;
    private String postTitle;
    private String commentContent;
}
