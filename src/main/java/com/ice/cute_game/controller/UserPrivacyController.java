package com.ice.cute_game.controller;

import com.ice.cute_game.entity.PrivacyUpdateDTO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.UserPrivacyService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/user")
@Tag(name = "用户资料与隐私", description = "隐私设置管理、他人资料公开查看")
public class UserPrivacyController {

    @Autowired
    private UserPrivacyService userPrivacyService;

    @Operation(summary = "获取他人公开资料")
    @GetMapping("/public-profile")
    public Result<?> getPublicProfile(@RequestParam Long userId) {
        return userPrivacyService.getPublicProfile(userId);
    }

    @Operation(summary = "获取他人公开隐私字段配置")
    @GetMapping("/public-privacy")
    public Result<?> getPublicPrivacy(@RequestParam Long userId) {
        return userPrivacyService.getPublicPrivacy(userId);
    }

    @Operation(summary = "获取我的隐私设置")
    @GetMapping("/privacy")
    public Result<?> getMyPrivacy(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return userPrivacyService.getMyPrivacy(userId);
    }

    @Operation(summary = "更新我的隐私设置")
    @PostMapping("/privacy/update")
    public Result<?> updatePrivacy(@RequestBody PrivacyUpdateDTO dto, HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return userPrivacyService.updatePrivacy(userId, dto);
    }

    @Operation(summary = "获取他人公开统计")
    @GetMapping("/public-stats")
    public Result<?> getPublicStats(@RequestParam Long userId) {
        return userPrivacyService.getPublicStats(userId);
    }
}
