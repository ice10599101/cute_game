package com.ice.cute_game.controller;

import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.RelationService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/relation")
@Tag(name = "社交关系", description = "关注、粉丝、好友列表功能")
public class RelationController {

    @Autowired
    private RelationService relationService;

    @Operation(summary = "关注/取消关注")
    @PostMapping("/toggle")
    public Result<String> toggleFollow(@RequestParam Long targetUserId, HttpServletRequest request) {
        Long currentUserId = UserContext.getCurrentUserId(request);
        if (currentUserId == null) return Result.error("请先登录！");

        return relationService.toggleFollow(currentUserId, targetUserId);
    }

    @Operation(summary = "关注列表")
    @GetMapping("/following")
    public Result<List<Map<String, Object>>> getFollowingList(@RequestParam(required = false) Long userId, HttpServletRequest request) {
        Long targetUserId = userId;
        if (targetUserId == null) {
            targetUserId = UserContext.getCurrentUserId(request);
        }
        if (targetUserId == null) return Result.error("请先登录！");

        return relationService.getFollowingList(targetUserId);
    }

    @Operation(summary = "粉丝列表")
    @GetMapping("/followers")
    public Result<List<Map<String, Object>>> getFollowersList(@RequestParam(required = false) Long userId, HttpServletRequest request) {
        Long targetUserId = userId;
        if (targetUserId == null) {
            targetUserId = UserContext.getCurrentUserId(request);
        }
        if (targetUserId == null) return Result.error("请先登录！");

        return relationService.getFollowersList(targetUserId);
    }

    @Operation(summary = "获取关注状态")
    @GetMapping("/status")
    public Result<Map<String, Object>> getFollowStatus(@RequestParam Long targetUserId, HttpServletRequest request) {
        Long currentUserId = UserContext.getCurrentUserId(request);
        if (currentUserId == null) return Result.error("请先登录！");

        return relationService.getFollowStatus(currentUserId, targetUserId);
    }
}