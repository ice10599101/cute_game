package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.Comment;
import com.ice.cute_game.entity.CommentVO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.mapper.CommentMapper;
import com.ice.cute_game.service.CommentService;
import com.ice.cute_game.service.UserService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements CommentService {

    @Autowired
    private UserService userService;

    @Autowired
    private com.ice.cute_game.service.UserStatisticsService userStatisticsService;

    @Autowired
    private com.ice.cute_game.service.MentionService mentionService;

    @Override
    public Result<?> addComment(Long postId, String content, Long userId) {
        if (content == null || content.trim().isEmpty()) {
            return Result.error("评论内容不能为空");
        }
        if (content.length() > 500) {
            return Result.error("评论内容不能超过500字");
        }
        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setContent(content.trim());
        comment.setCreatedAt(LocalDateTime.now());
        this.save(comment);
        userStatisticsService.incrementCommentsLikes(userId, comment.getId(), "comment");

        if (content.contains("@")) {
            mentionService.parseAndCreateMentions(userId, postId, comment.getId(), content, "comment");
        }

        return Result.success("评论成功！");
    }

    @Override
    public Result<List<CommentVO>> getCommentsByPostId(Long postId) {
        List<Comment> comments = this.lambdaQuery()
                .eq(Comment::getPostId, postId)
                .orderByDesc(Comment::getCreatedAt)
                .list();

        Set<Long> userIds = comments.stream()
                .map(Comment::getUserId)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty() ? Map.of() :
                userService.listByIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        List<CommentVO> voList = new ArrayList<>();
        for (Comment c : comments) {
            CommentVO vo = new CommentVO();
            BeanUtils.copyProperties(c, vo);

            User user = userMap.get(c.getUserId());
            if (user != null) {
                vo.setNickname(user.getNickname());
                vo.setAvatar(user.getAvatar());
                vo.setJob(user.getJob());
            }
            voList.add(vo);
        }
        return Result.success(voList);
    }
}
