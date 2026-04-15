package com.ice.cute_game.service;

import com.ice.cute_game.entity.ConversationVO;
import com.ice.cute_game.entity.PrivateMessageVO;
import com.ice.cute_game.entity.Result;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface PrivateMessageService {
    Result<?> sendMessage(Long senderId, Long receiverId, String content);
    Result<?> sendImageMessage(Long senderId, Long receiverId, MultipartFile file);
    Result<List<PrivateMessageVO>> getConversation(Long userId, Long otherUserId, Integer page, Integer size);
    Result<List<ConversationVO>> getConversations(Long userId);
    Result<?> markAsRead(Long userId, Long otherUserId);
    Result<Integer> getUnreadCount(Long userId);
}
