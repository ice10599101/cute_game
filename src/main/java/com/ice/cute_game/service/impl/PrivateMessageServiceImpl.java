package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ice.cute_game.entity.ConversationVO;
import com.ice.cute_game.entity.PrivateMessage;
import com.ice.cute_game.entity.PrivateMessageVO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.mapper.PrivateMessageMapper;
import com.ice.cute_game.service.BlacklistService;
import com.ice.cute_game.service.FileUploadService;
import com.ice.cute_game.service.PrivateMessageService;
import com.ice.cute_game.service.UserService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PrivateMessageServiceImpl implements PrivateMessageService {

    @Autowired
    private PrivateMessageMapper privateMessageMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private BlacklistService blacklistService;

    @Autowired
    private FileUploadService fileUploadService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> sendMessage(Long senderId, Long receiverId, String content) {
        if (content == null || content.trim().isEmpty()) {
            return Result.error("消息内容不能为空~");
        }

        if (senderId.equals(receiverId)) {
            return Result.error("不能给自己发消息~");
        }

        User receiver = userService.getById(receiverId);
        if (receiver == null) {
            return Result.error("接收用户不存在~");
        }

        if (blacklistService.isBlocked(senderId, receiverId)) {
            return Result.error("对方已将您拉黑，无法发送消息~");
        }

        PrivateMessage message = new PrivateMessage();
        message.setSenderId(senderId);
        message.setReceiverId(receiverId);
        message.setContent(content.trim());
        message.setIsRead(false);
        message.setCreatedAt(LocalDateTime.now());
        privateMessageMapper.insert(message);

        return Result.success("消息发送成功~");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> sendImageMessage(Long senderId, Long receiverId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.error("请选择一张图片发送~");
        }

        if (senderId.equals(receiverId)) {
            return Result.error("不能给自己发消息~");
        }

        User receiver = userService.getById(receiverId);
        if (receiver == null) {
            return Result.error("接收用户不存在~");
        }

        if (blacklistService.isBlocked(senderId, receiverId)) {
            return Result.error("对方已将您拉黑，无法发送消息~");
        }

        if (file.getSize() > 10 * 1024 * 1024) {
            return Result.error("图片大小不能超过10MB~");
        }

        try {
            String imageUrl = fileUploadService.uploadImage(file, "message");

            PrivateMessage message = new PrivateMessage();
            message.setSenderId(senderId);
            message.setReceiverId(receiverId);
            message.setContent("[图片]" + imageUrl);
            message.setIsRead(false);
            message.setCreatedAt(LocalDateTime.now());
            privateMessageMapper.insert(message);

            return Result.success("图片发送成功~");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @Override
    public Result<List<PrivateMessageVO>> getConversation(Long userId, Long otherUserId, Integer page, Integer size) {
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 20;
        if (size > 100) size = 100;

        LambdaQueryWrapper<PrivateMessage> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.and(wrapper -> wrapper
                .eq(PrivateMessage::getSenderId, userId)
                .eq(PrivateMessage::getReceiverId, otherUserId)
        ).or(wrapper -> wrapper
                .eq(PrivateMessage::getSenderId, otherUserId)
                .eq(PrivateMessage::getReceiverId, userId)
        );
        queryWrapper.orderByDesc(PrivateMessage::getCreatedAt);

        Page<PrivateMessage> pageResult = privateMessageMapper.selectPage(new Page<>(page, size), queryWrapper);

        List<PrivateMessageVO> result = new ArrayList<>();
        Set<Long> userIds = new java.util.HashSet<>();
        for (PrivateMessage message : pageResult.getRecords()) {
            userIds.add(message.getSenderId());
            userIds.add(message.getReceiverId());
        }
        Map<Long, User> userMap = userIds.isEmpty() ? Map.of() :
                userService.listByIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        for (PrivateMessage message : pageResult.getRecords()) {
            PrivateMessageVO vo = new PrivateMessageVO();
            BeanUtils.copyProperties(message, vo);

            User sender = userMap.get(message.getSenderId());
            if (sender != null) {
                vo.setSenderNickname(sender.getNickname());
                vo.setSenderAvatar(sender.getAvatar());
            }

            User receiver = userMap.get(message.getReceiverId());
            if (receiver != null) {
                vo.setReceiverNickname(receiver.getNickname());
                vo.setReceiverAvatar(receiver.getAvatar());
            }

            result.add(vo);
        }

        return Result.success(result);
    }

    @Override
    public Result<List<ConversationVO>> getConversations(Long userId) {
        LambdaQueryWrapper<PrivateMessage> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(PrivateMessage::getSenderId, userId)
                .or()
                .eq(PrivateMessage::getReceiverId, userId);
        queryWrapper.orderByDesc(PrivateMessage::getCreatedAt);

        List<PrivateMessage> allMessages = privateMessageMapper.selectList(queryWrapper);

        Set<Long> otherUserIds = new java.util.HashSet<>();
        for (PrivateMessage message : allMessages) {
            Long otherUserId = message.getSenderId().equals(userId) ? message.getReceiverId() : message.getSenderId();
            otherUserIds.add(otherUserId);
        }
        Map<Long, User> userMap = otherUserIds.isEmpty() ? Map.of() :
                userService.listByIds(otherUserIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        Map<Long, ConversationVO> conversationMap = new HashMap<>();

        for (PrivateMessage message : allMessages) {
            Long otherUserId = message.getSenderId().equals(userId) ? message.getReceiverId() : message.getSenderId();

            if (!conversationMap.containsKey(otherUserId)) {
                ConversationVO conversation = new ConversationVO();
                conversation.setUserId(otherUserId);

                User user = userMap.get(otherUserId);
                if (user != null) {
                    conversation.setNickname(user.getNickname());
                    conversation.setAvatar(user.getAvatar());
                }

                conversation.setLastMessage(message.getContent());
                conversation.setLastMessageTime(message.getCreatedAt());

                LambdaQueryWrapper<PrivateMessage> unreadQuery = new LambdaQueryWrapper<>();
                unreadQuery.eq(PrivateMessage::getSenderId, otherUserId);
                unreadQuery.eq(PrivateMessage::getReceiverId, userId);
                unreadQuery.eq(PrivateMessage::getIsRead, false);
                Long unreadCount = privateMessageMapper.selectCount(unreadQuery);
                conversation.setUnreadCount(unreadCount != null ? unreadCount.intValue() : 0);

                conversationMap.put(otherUserId, conversation);
            }
        }

        List<ConversationVO> result = new ArrayList<>(conversationMap.values());
        result.sort((a, b) -> b.getLastMessageTime().compareTo(a.getLastMessageTime()));

        return Result.success(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> markAsRead(Long userId, Long otherUserId) {
        LambdaUpdateWrapper<PrivateMessage> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(PrivateMessage::getSenderId, otherUserId)
                .eq(PrivateMessage::getReceiverId, userId)
                .eq(PrivateMessage::getIsRead, false)
                .set(PrivateMessage::getIsRead, true);
        privateMessageMapper.update(null, updateWrapper);
        return Result.success();
    }

    @Override
    public Result<Integer> getUnreadCount(Long userId) {
        LambdaQueryWrapper<PrivateMessage> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(PrivateMessage::getReceiverId, userId);
        queryWrapper.eq(PrivateMessage::getIsRead, false);
        Long count = privateMessageMapper.selectCount(queryWrapper);
        return Result.success(count != null ? count.intValue() : 0);
    }
}
