package com.ice.cute_game.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ice.cute_game.entity.BlogComment;
import com.ice.cute_game.entity.BlogCommentVO;
import com.ice.cute_game.entity.PageVO;
import com.ice.cute_game.entity.Result;

public interface BlogCommentService extends IService<BlogComment> {

    Result<?> addComment(Long blogId, String content, Long parentId, Long replyToUserId, Long userId);

    Result<PageVO<BlogCommentVO>> getCommentsByBlogId(Long blogId, Long currentUserId, Integer page, Integer size);

    Result<?> deleteComment(Long commentId, Long userId);

    Result<Integer> likeComment(Long commentId, Long userId);
}
