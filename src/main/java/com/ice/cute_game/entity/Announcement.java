package com.ice.cute_game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("announcement")
public class Announcement {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String content;
    private String type;       // notice / urgent / event
    private Integer pinned;    // 0-普通, 1-置顶
    private Long authorId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
