package com.ice.cute_game.controller;

import com.ice.cute_game.entity.GameStatisticsVO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.GameStatisticsService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/game-statistics")
@Tag(name = "游戏热度统计", description = "游戏数据分析、游戏热度、玩家分布")
public class GameStatisticsController {

    @Autowired
    private GameStatisticsService gameStatisticsService;

    @Operation(summary = "获取游戏热度排行榜")
    @GetMapping("/hot-list")
    public Result<List<GameStatisticsVO>> getGameHotList(@RequestParam(required = false, defaultValue = "total") String type) {
        return gameStatisticsService.getGameHotList(type);
    }

    @Operation(summary = "获取游戏数据概览")
    @GetMapping("/overview")
    public Result<Map<String, Object>> getGameOverview() {
        return gameStatisticsService.getGameOverview();
    }

    @Operation(summary = "记录游戏游玩")
    @PostMapping("/record")
    public Result<?> recordGamePlay(
            HttpServletRequest request,
            @RequestParam Long gameId,
            @RequestParam(required = false) Integer playTime,
            @RequestParam(required = false) Integer score
    ) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return gameStatisticsService.recordGamePlay(gameId, userId, playTime, score);
    }
}
