package com.ice.cute_game.controller;

import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.PrivateMessageService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/message")
@Tag(name = "私信系统", description = "用户间私信聊天功能")
public class PrivateMessageController {

    @Autowired
    private PrivateMessageService privateMessageService;

    @Operation(summary = "发送私信")
    @PostMapping("/send")
    public Result<?> sendMessage(HttpServletRequest request, @RequestParam Long receiverId, @RequestParam String content) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return privateMessageService.sendMessage(userId, receiverId, content);
    }

    @Operation(summary = "发送图片私信")
    @PostMapping("/send-image")
    public Result<?> sendImageMessage(HttpServletRequest request, @RequestParam Long receiverId, @RequestParam("file") MultipartFile file) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return privateMessageService.sendImageMessage(userId, receiverId, file);
    }

    @Operation(summary = "获取与某用户的聊天记录")
    @GetMapping("/conversation")
    public Result<?> getConversation(
            HttpServletRequest request,
            @RequestParam Long otherUserId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return privateMessageService.getConversation(userId, otherUserId, page, size);
    }

    @Operation(summary = "获取我的会话列表")
    @GetMapping("/conversations")
    public Result<?> getConversations(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return privateMessageService.getConversations(userId);
    }

    @Operation(summary = "标记与某用户的消息为已读")
    @PostMapping("/mark-read")
    public Result<?> markAsRead(HttpServletRequest request, @RequestParam Long otherUserId) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return privateMessageService.markAsRead(userId, otherUserId);
    }

    @Operation(summary = "获取未读消息总数")
    @GetMapping("/unread-count")
    public Result<?> getUnreadCount(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return privateMessageService.getUnreadCount(userId);
    }
}
