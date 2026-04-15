package com.ice.cute_game.controller;

import com.ice.cute_game.entity.GameRating;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.GameRatingService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/game-rating")
@Tag(name = "游戏评分", description = "用户给游戏打分功能（需先玩游戏）")
public class GameRatingController {

    @Autowired
    private GameRatingService gameRatingService;

    @Operation(summary = "给游戏评分", description = "评分范围1-5星，必须玩过游戏才能评分")
    @PostMapping("/rate")
    public Result<?> rateGame(
            @RequestParam Long gameId,
            @RequestParam Integer rating,
            @RequestParam(required = false) String comment,
            HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        
        if (gameId == null || gameId <= 0) {
            return Result.error("游戏ID无效");
        }
        if (rating == null || rating < 1 || rating > 5) {
            return Result.error("评分必须在1-5之间");
        }
        if (comment != null && comment.length() > 500) {
            return Result.error("评价内容不能超过500字");
        }
        
        return gameRatingService.rateGame(userId, gameId, rating, comment);
    }

    @Operation(summary = "检查是否可以评分", description = "检查用户是否玩过该游戏")
    @GetMapping("/can-rate")
    public Result<Boolean> checkCanRate(
            @RequestParam Long gameId,
            HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.success(false);
        return gameRatingService.checkCanRate(userId, gameId);
    }

    @Operation(summary = "获取用户对该游戏的评分")
    @GetMapping("/my-rating")
    public Result<GameRating> getUserRating(
            @RequestParam Long gameId,
            HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.success(null);
        return gameRatingService.getUserRating(userId, gameId);
    }

    @Operation(summary = "获取游戏评分统计", description = "返回平均分和总评分数")
    @GetMapping("/stats/{gameId}")
    public Result<Map<String, Object>> getGameRatingStats(@PathVariable Long gameId) {
        return gameRatingService.getGameRatingStats(gameId);
    }

    @Operation(summary = "获取游戏评分列表", description = "分页获取游戏的所有评分")
    @GetMapping("/list/{gameId}")
    public Result<List<Map<String, Object>>> getGameRatings(
            @PathVariable Long gameId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return gameRatingService.getGameRatings(gameId, page, size);
    }
}
