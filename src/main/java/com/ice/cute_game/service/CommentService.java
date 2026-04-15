package com.ice.cute_game.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ice.cute_game.entity.Comment;
import com.ice.cute_game.entity.CommentVO;
import com.ice.cute_game.entity.Result;

import java.util.List;

public interface CommentService extends IService<Comment> {

    /**
     * 添加评论
     */
    Result<?> addComment(Long postId, String content, Long userId);

    /**
     * 获取指定动态的所有评论
     */
    Result<List<CommentVO>> getCommentsByPostId(Long postId);
}