package com.ice.cute_game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("mention")
public class Mention {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long mentionedUserId;
    private Long postId;
    private Long commentId;
    private String type;
    private Boolean isRead;
    private LocalDateTime createdAt;
}
