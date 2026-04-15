package com.ice.cute_game.controller;

import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.service.BlacklistService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/blacklist")
@Tag(name = "黑名单管理", description = "用户黑名单功能")
public class BlacklistController {

    @Autowired
    private BlacklistService blacklistService;

    @Operation(summary = "添加到黑名单")
    @PostMapping("/add")
    public Result<?> addToBlacklist(HttpServletRequest request, @RequestParam Long blockedUserId) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return blacklistService.addToBlacklist(userId, blockedUserId);
    }

    @Operation(summary = "从黑名单移除")
    @PostMapping("/remove")
    public Result<?> removeFromBlacklist(HttpServletRequest request, @RequestParam Long blockedUserId) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return blacklistService.removeFromBlacklist(userId, blockedUserId);
    }

    @Operation(summary = "获取我的黑名单列表")
    @GetMapping("/list")
    public Result<List<User>> getBlacklist(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return blacklistService.getBlacklist(userId);
    }
}
