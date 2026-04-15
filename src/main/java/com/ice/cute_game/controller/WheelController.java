package com.ice.cute_game.controller;

import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.WheelService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/wheel")
@Tag(name = "幸运转盘", description = "幸运转盘抽奖功能")
public class WheelController {

    @Autowired
    private WheelService wheelService;

    @Operation(summary = "获取今日抽奖次数")
    @GetMapping("/info")
    public Result<Map<String, Object>> getWheelInfo(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return wheelService.getWheelInfo(userId);
    }

    @Operation(summary = "免费抽奖")
    @PostMapping("/spin-free")
    public Result<Map<String, Object>> spinFree(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return wheelService.spinFree(userId);
    }

    @Operation(summary = "金币抽奖")
    @PostMapping("/spin-coin")
    public Result<Map<String, Object>> spinCoin(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return wheelService.spinCoin(userId);
    }
}
