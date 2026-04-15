package com.ice.cute_game.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ConversationVO {
    private Long userId;
    private String nickname;
    private String avatar;
    private String lastMessage;
    private LocalDateTime lastMessageTime;
    private Integer unreadCount;
}
