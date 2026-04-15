package com.ice.cute_game.controller;

import com.ice.cute_game.entity.MentionVO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.MentionService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/mention")
@Tag(name = "@提及功能", description = "在动态和评论中@其他用户")
public class MentionController {

    @Autowired
    private MentionService mentionService;

    @Operation(summary = "获取我的@通知列表")
    @GetMapping("/my-mentions")
    public Result<List<MentionVO>> getMyMentions(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return mentionService.getMyMentions(userId, page, size);
    }

    @Operation(summary = "获取未读@通知数量")
    @GetMapping("/unread-count")
    public Result<Integer> getUnreadCount(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.success(0);
        return mentionService.getUnreadCount(userId);
    }

    @Operation(summary = "标记单条@通知为已读")
    @PostMapping("/mark-read/{mentionId}")
    public Result<?> markAsRead(@PathVariable Long mentionId, HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return mentionService.markAsRead(userId, mentionId);
    }

    @Operation(summary = "标记所有@通知为已读")
    @PostMapping("/mark-all-read")
    public Result<?> markAllAsRead(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return mentionService.markAllAsRead(userId);
    }
}
