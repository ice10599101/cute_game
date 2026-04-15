package com.ice.cute_game.controller;

import com.ice.cute_game.entity.Competition;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.CompetitionService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/competition")
@Tag(name = "限时比赛", description = "比赛报名、打榜及专属排行榜")
public class CompetitionController {

    @Autowired
    private CompetitionService competitionService;

    @Operation(summary = "获取当前进行中的比赛")
    @GetMapping("/active")
    public Result<Competition> getActiveCompetition() {
        return competitionService.getActiveCompetition();
    }

    @Operation(summary = "报名比赛 (需支付10金币)")
    @PostMapping("/register")
    public Result<?> registerCompetition(@RequestParam Long competitionId, HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return competitionService.registerCompetition(competitionId, userId);
    }

    @Operation(summary = "提交比赛成绩", description = "必须先报名")
    @PostMapping("/upload-score")
    public Result<?> uploadScore(
            @RequestParam Long competitionId,
            @RequestParam Double score,
            HttpServletRequest request) {

        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");

        return competitionService.uploadCompetitionScore(competitionId, userId, score);
    }

    @Operation(summary = "获取比赛专属排行榜")
    @GetMapping("/leaderboard")
    public Result<List<Map<String, Object>>> getLeaderboard(@RequestParam Long competitionId) {
        return competitionService.getCompetitionLeaderboard(competitionId);
    }

    @Operation(summary = "获取比赛大厅列表", description = "包含历史、进行中、即将开始的比赛")
    @GetMapping("/list")
    public Result<List<Competition>> getCompetitionList() {
        // 按照创建时间倒序排，最新的比赛在最前面
        List<Competition> list = competitionService.lambdaQuery()
                .orderByDesc(Competition::getCreatedAt)
                .list();
        return Result.success(list);
    }

    @Operation(summary = "获取单场比赛详情")
    @GetMapping("/detail")
    public Result<Competition> getCompetitionDetail(@RequestParam Long competitionId) {
        Competition comp = competitionService.getById(competitionId);
        if (comp == null) return Result.error("比赛不存在");
        return Result.success(comp);
    }
}