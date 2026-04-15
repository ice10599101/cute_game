package com.ice.cute_game.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class FavoriteVO {
    private Long id;
    private Long userId;
    private Long targetId;
    private String type;
    private String targetName;
    private String targetAvatar;
    private LocalDateTime createdAt;
}
