package com.ice.cute_game.controller;

import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.EntertainmentService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/entertainment")
@Tag(name = "互动娱乐", description = "签到、金币、抽奖等经济系统功能")
public class EntertainmentController {

    @Autowired
    private EntertainmentService entertainmentService;

    @Operation(summary = "每日签到")
    @PostMapping("/sign-in")
    public Result<Map<String, Object>> signIn(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");

        return entertainmentService.signIn(userId);
    }

    @Operation(summary = "获取我的财富信息")
    @GetMapping("/my-wallet")
    public Result<Map<String, Object>> getMyWallet(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");

        return entertainmentService.getMyWallet(userId);
    }

    @Operation(summary = "幸运抽奖")
    @PostMapping("/lottery")
    public Result<Map<String, Object>> lottery(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");

        return entertainmentService.lottery(userId);
    }
}