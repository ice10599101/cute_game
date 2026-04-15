package com.ice.cute_game.entity;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class BlogVO {
    private Long id;
    private Long userId;
    private String title;
    private String content;
    private String coverImage;
    private String summary;
    private String category;
    private List<String> tags;
    private Integer status;
    private Integer viewCount;
    private Integer likeCount;
    private Integer shareCount;
    private Integer bookmarkCount;
    private Boolean isTop;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String authorName;
    private String authorAvatar;
    private Boolean hasLiked;
    private Boolean hasBookmarked;
}
