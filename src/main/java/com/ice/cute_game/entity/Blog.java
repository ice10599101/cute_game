package com.ice.cute_game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("blog")
public class Blog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String title;
    private String content;
    private String coverImage;
    private String summary;
    private String category;
    private String tags;
    private Integer status;
    private Integer viewCount;
    private Integer likeCount;
    private Integer shareCount;
    private Integer bookmarkCount;
    private Boolean isTop;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
