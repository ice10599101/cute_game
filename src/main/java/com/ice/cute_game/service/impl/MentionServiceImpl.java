package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.*;
import com.ice.cute_game.mapper.MentionMapper;
import com.ice.cute_game.service.MentionService;
import com.ice.cute_game.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MentionServiceImpl extends ServiceImpl<MentionMapper, Mention> implements MentionService {

    @Autowired
    private MentionMapper mentionMapper;

    @Override
    public void createMention(Long userId, Long mentionedUserId, Long postId, Long commentId, String type) {
        if (userId.equals(mentionedUserId)) {
            return;
        }
        
        Mention mention = new Mention();
        mention.setUserId(userId);
        mention.setMentionedUserId(mentionedUserId);
        mention.setPostId(postId);
        mention.setCommentId(commentId);
        mention.setType(type);
        mention.setIsRead(false);
        mention.setCreatedAt(LocalDateTime.now());
        this.save(mention);
    }

    @Override
    public void parseAndCreateMentions(Long userId, Long postId, Long commentId, String content, String type) {
        Pattern pattern = Pattern.compile("@([\\u4e00-\\u9fa5\\w]+)");
        Matcher matcher = pattern.matcher(content);
        
        List<String> mentionedNames = new ArrayList<>();
        while (matcher.find()) {
            mentionedNames.add(matcher.group(1));
        }
        
        if (mentionedNames.isEmpty()) {
            return;
        }
        
        for (String name : mentionedNames) {
            LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(User::getNickname, name);
            User mentionedUser = userService.getOne(queryWrapper);
            
            if (mentionedUser != null) {
                createMention(userId, mentionedUser.getId(), postId, commentId, type);
            }
        }
    }

    @Override
    public Result<List<MentionVO>> getMyMentions(Long userId, int page, int size) {
        int offset = (page - 1) * size;
        List<MentionVO> mentions = mentionMapper.findMentionNotifications(userId, offset, size);
        return Result.success(mentions);
    }

    @Override
    public Result<Integer> getUnreadCount(Long userId) {
        int count = mentionMapper.countUnread(userId);
        return Result.success(count);
    }

    @Override
    public Result<?> markAsRead(Long userId, Long mentionId) {
        Mention mention = this.getById(mentionId);
        if (mention == null) {
            return Result.error("通知不存在");
        }
        if (!mention.getMentionedUserId().equals(userId)) {
            return Result.error("无权操作");
        }
        mention.setIsRead(true);
        this.updateById(mention);
        return Result.success("已标记为已读");
    }

    @Override
    public Result<?> markAllAsRead(Long userId) {
        this.lambdaUpdate()
                .eq(Mention::getMentionedUserId, userId)
                .eq(Mention::getIsRead, false)
                .set(Mention::getIsRead, true)
                .update();
        return Result.success("全部已标记为已读");
    }
    
    @Autowired
    private UserService userService;
}
