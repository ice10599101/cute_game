package com.ice.cute_game.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PrivateMessageVO {
    private Long id;
    private Long senderId;
    private String senderNickname;
    private String senderAvatar;
    private Long receiverId;
    private String receiverNickname;
    private String receiverAvatar;
    private String content;
    private Boolean isRead;
    private LocalDateTime createdAt;
}
