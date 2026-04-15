package com.ice.cute_game.controller;

import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.AchievementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/achievement")
@Tag(name = "成就系统", description = "永久成就解锁与荣誉墙")
public class AchievementController {

    @Autowired
    private AchievementService achievementService;

    @Operation(summary = "获取指定用户的成就列表", description = "传userId查他人，不传查自己")
    @GetMapping("/my-list")
    public Result<?> getMyAchievements(
            @RequestParam(required = false) Long userId,
            HttpServletRequest request) {
        if (userId == null) {
            Long currentUserId = (Long) request.getAttribute("userId");
            if (currentUserId == null) return Result.error("请先登录！");
            userId = currentUserId;
        }
        return achievementService.getMyAchievements(userId);
    }
}
