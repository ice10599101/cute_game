package com.ice.cute_game.entity;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class BlogCommentVO {
    private Long id;
    private Long blogId;
    private Long userId;
    private Long parentId;
    private Long replyToUserId;
    private String content;
    private Integer likeCount;
    private Boolean hasLiked;
    private LocalDateTime createdAt;
    private String nickname;
    private String avatar;
    private String replyToNickname;
    private List<BlogCommentVO> replies;
}
