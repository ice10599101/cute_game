package com.ice.cute_game.service;

import com.ice.cute_game.entity.Mention;
import com.ice.cute_game.entity.MentionVO;
import com.ice.cute_game.entity.Result;

import java.util.List;

public interface MentionService {
    
    void createMention(Long userId, Long mentionedUserId, Long postId, Long commentId, String type);
    
    void parseAndCreateMentions(Long userId, Long postId, Long commentId, String content, String type);
    
    Result<List<MentionVO>> getMyMentions(Long userId, int page, int size);
    
    Result<Integer> getUnreadCount(Long userId);
    
    Result<?> markAsRead(Long userId, Long mentionId);
    
    Result<?> markAllAsRead(Long userId);
}
