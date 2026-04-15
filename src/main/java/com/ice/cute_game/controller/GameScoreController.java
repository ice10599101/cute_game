package com.ice.cute_game.controller;

import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.GameScoreService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/game-score")
@Tag(name = "游戏竞技", description = "支持多游戏分类的独立排行榜系统")
public class GameScoreController {

    @Autowired
    private GameScoreService gameScoreService;


    @Operation(summary = "上传指定游戏的分数")
    @PostMapping("/upload-score")
    public Result<?> uploadScore(@RequestParam Long gameId, @RequestParam Double score, HttpServletRequest request) {

        Long userId = UserContext.getUserId(request, null);
        if (userId == null) return Result.error("未能识别身份，请重新登录！(Debug:分数上传无ID)");
        return gameScoreService.uploadScore(userId, gameId, score);
    }

    @Operation(summary = "获取指定游戏的排行榜")
    @GetMapping("/leaderboard")
    public Result<List<Map<String, Object>>> getLeaderboard(
            @RequestParam Long gameId,
            @Parameter(description = "all/month/week") @RequestParam(defaultValue = "all") String type) {
        return gameScoreService.getLeaderboard(gameId, type);
    }

    @Operation(summary = "获取我的专属排名")
    @GetMapping("/my-rank")
    public Result<Map<String, Object>> getMyRank(
            @RequestParam Long gameId,
            @Parameter(description = "all/month/week") @RequestParam(defaultValue = "all") String type,
            @RequestParam(required = false) Long userId, // 🌟 接收前端为了看别人资料传过来的 userId
            HttpServletRequest request) {

        // 🌟 动态获取 ID：前端传了就用前端的，没传就从 Token 里解析
        Long finalId = UserContext.getUserId(request, userId);
        if (finalId == null) return Result.error("未能识别身份，请重新登录！(Debug:排名查询无ID)");

        return gameScoreService.getMyRank(finalId, gameId, type);
    }
}