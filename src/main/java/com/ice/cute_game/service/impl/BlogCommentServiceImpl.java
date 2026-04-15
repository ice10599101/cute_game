package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.BlogComment;
import com.ice.cute_game.entity.BlogCommentVO;
import com.ice.cute_game.entity.PageVO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.mapper.BlogCommentMapper;
import com.ice.cute_game.service.BlogCommentService;
import com.ice.cute_game.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class BlogCommentServiceImpl extends ServiceImpl<BlogCommentMapper, BlogComment> implements BlogCommentService {

    @Autowired
    private UserService userService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> addComment(Long blogId, String content, Long parentId, Long replyToUserId, Long userId) {
        if (content == null || content.trim().isEmpty()) {
            return Result.error("评论内容不能为空");
        }
        if (content.length() > 1000) {
            return Result.error("评论内容不能超过1000字");
        }

        BlogComment comment = new BlogComment();
        comment.setBlogId(blogId);
        comment.setUserId(userId);
        comment.setContent(content.trim());
        comment.setLikeCount(0);
        comment.setCreatedAt(LocalDateTime.now());

        if (parentId != null) {
            BlogComment parent = this.getById(parentId);
            if (parent == null || !parent.getBlogId().equals(blogId)) {
                return Result.error("回复的评论不存在");
            }
            comment.setParentId(parentId);
        }

        if (replyToUserId != null) {
            User replyToUser = userService.getById(replyToUserId);
            if (replyToUser == null) {
                return Result.error("回复的用户不存在");
            }
            comment.setReplyToUserId(replyToUserId);
        }

        this.save(comment);
        return Result.success("评论成功");
    }

    @Override
    public Result<PageVO<BlogCommentVO>> getCommentsByBlogId(Long blogId, Long currentUserId, Integer page, Integer size) {
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 20;
        if (size > 100) size = 100;

        LambdaQueryWrapper<BlogComment> topQuery = new LambdaQueryWrapper<>();
        topQuery.eq(BlogComment::getBlogId, blogId)
                .isNull(BlogComment::getParentId)
                .orderByAsc(BlogComment::getCreatedAt);
        Page<BlogComment> topPage = this.page(new Page<>(page, size), topQuery);

        List<BlogComment> topComments = topPage.getRecords();
        if (topComments.isEmpty()) {
            PageVO<BlogCommentVO> pageVO = new PageVO<>();
            pageVO.setRecords(new ArrayList<>());
            pageVO.setTotal(0L);
            pageVO.setPages(1L);
            pageVO.setCurrent((long) page);
            pageVO.setSize((long) size);
            pageVO.setHasNext(false);
            pageVO.setHasPrevious(false);
            return Result.success(pageVO);
        }

        List<Long> topIds = topComments.stream().map(BlogComment::getId).collect(Collectors.toList());

        LambdaQueryWrapper<BlogComment> replyQuery = new LambdaQueryWrapper<>();
        replyQuery.eq(BlogComment::getBlogId, blogId)
                .in(BlogComment::getParentId, topIds)
                .orderByAsc(BlogComment::getCreatedAt);
        List<BlogComment> replies = this.list(replyQuery);

        List<BlogComment> allComments = new ArrayList<>(topComments);
        allComments.addAll(replies);

        Set<Long> userIds = allComments.stream()
                .map(BlogComment::getUserId)
                .collect(Collectors.toSet());
        allComments.stream()
                .filter(c -> c.getReplyToUserId() != null)
                .forEach(c -> userIds.add(c.getReplyToUserId()));

        Map<Long, User> userMap = userIds.isEmpty() ? Map.of() :
                userService.listByIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));

        Map<Long, BlogCommentVO> voMap = new LinkedHashMap<>();
        for (BlogComment c : allComments) {
            BlogCommentVO vo = convertToVO(c, currentUserId, userMap);
            vo.setReplies(new ArrayList<>());
            voMap.put(c.getId(), vo);
        }

        List<BlogCommentVO> tree = new ArrayList<>();
        for (BlogCommentVO vo : voMap.values()) {
            if (vo.getParentId() == null) {
                tree.add(vo);
            } else {
                BlogCommentVO parent = voMap.get(vo.getParentId());
                if (parent != null) {
                    parent.getReplies().add(vo);
                }
            }
        }

        PageVO<BlogCommentVO> pageVO = new PageVO<>();
        pageVO.setRecords(tree);
        pageVO.setTotal(topPage.getTotal());
        pageVO.setPages(topPage.getPages());
        pageVO.setCurrent(topPage.getCurrent());
        pageVO.setSize(topPage.getSize());
        pageVO.setHasNext(topPage.hasNext());
        pageVO.setHasPrevious(topPage.hasPrevious());
        return Result.success(pageVO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> deleteComment(Long commentId, Long userId) {
        BlogComment comment = this.getById(commentId);
        if (comment == null) {
            return Result.error("评论不存在");
        }
        if (!comment.getUserId().equals(userId)) {
            return Result.error("无权删除此评论");
        }

        this.remove(new LambdaQueryWrapper<BlogComment>()
                .eq(BlogComment::getParentId, commentId));

        this.removeById(commentId);
        redisTemplate.delete("comment:like:" + commentId);
        return Result.success("评论已删除");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Integer> likeComment(Long commentId, Long userId) {
        BlogComment comment = this.getById(commentId);
        if (comment == null) {
            return Result.error("评论不存在");
        }

        String key = "comment:like:" + commentId;
        Boolean isMember = redisTemplate.opsForSet().isMember(key, userId.toString());

        if (Boolean.FALSE.equals(isMember)) {
            redisTemplate.opsForSet().add(key, userId.toString());
            this.lambdaUpdate()
                    .setSql("like_count = like_count + 1")
                    .eq(BlogComment::getId, commentId).update();
        } else {
            redisTemplate.opsForSet().remove(key, userId.toString());
            this.lambdaUpdate()
                    .setSql("like_count = CASE WHEN like_count > 0 THEN like_count - 1 ELSE 0 END")
                    .eq(BlogComment::getId, commentId).update();
        }

        Long likeSize = redisTemplate.opsForSet().size(key);
        return Result.success(likeSize != null ? likeSize.intValue() : 0);
    }

    private BlogCommentVO convertToVO(BlogComment c, Long currentUserId, Map<Long, User> userMap) {
        BlogCommentVO vo = new BlogCommentVO();
        vo.setId(c.getId());
        vo.setBlogId(c.getBlogId());
        vo.setUserId(c.getUserId());
        vo.setParentId(c.getParentId());
        vo.setReplyToUserId(c.getReplyToUserId());
        vo.setContent(c.getContent());
        vo.setLikeCount(c.getLikeCount() != null ? c.getLikeCount() : 0);
        vo.setCreatedAt(c.getCreatedAt());

        User user = userMap.get(c.getUserId());
        if (user != null) {
            vo.setNickname(user.getNickname() != null ? user.getNickname() : "萌友");
            vo.setAvatar(user.getAvatar());
        }

        if (c.getReplyToUserId() != null) {
            User replyToUser = userMap.get(c.getReplyToUserId());
            if (replyToUser != null) {
                vo.setReplyToNickname(replyToUser.getNickname() != null ? replyToUser.getNickname() : "萌友");
            }
        }

        boolean hasLiked = false;
        if (currentUserId != null) {
            String redisKey = "comment:like:" + c.getId();
            hasLiked = Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(redisKey, currentUserId.toString()));
        }
        vo.setHasLiked(hasLiked);

        return vo;
    }
}
