package com.ice.cute_game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("user_favorite")
public class UserFavorite {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;     // 收藏者的ID
    private Long targetId;   // 被收藏的物品ID (动态ID / 游戏ID)
    private String type;     // 收藏类型: post 或 game
    private LocalDateTime createdAt;
}