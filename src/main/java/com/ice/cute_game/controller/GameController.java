package com.ice.cute_game.controller;

import com.ice.cute_game.entity.Game;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.service.GameService;
import com.ice.cute_game.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController


@RequestMapping("/api/game")
@Tag(name = "游戏中心", description = "小游戏库展示与详情、排行榜数据")
public class GameController {

    @Autowired
    private GameService gameService;

    @Autowired
    private UserService userService;

    @Operation(summary = "获取已上架的游戏列表")
    @GetMapping("/list")
    public Result<List<Game>> getActiveGames() {

        return gameService.getActiveGames();
    }

    @Operation(summary = "首页热门游戏列表")
    @GetMapping("/hot-list")
    public Result<List<Game>> getHotGames() {
        // 逻辑：查询前 6 个热门游戏
        List<Game> hotGames = gameService.lambdaQuery()
                .eq(Game::getStatus, 1) // 假设 1 是已上架
                .orderByDesc(Game::getPlayCount) // 按播放/游玩量排序
                .last("limit 6")
                .list();
        return Result.success(hotGames);
    }

    @Operation(summary = "首页排行榜")
    @GetMapping("/leaderboard")
    public Result<List<User>> getLeaderboard() {
        List<User> topUsers = userService.lambdaQuery()
                .select(User::getId, User::getUsername, User::getNickname, User::getAvatar, User::getCoins)
                .orderByDesc(User::getCoins)
                .last("limit 5")
                .list();
        return Result.success(topUsers);
    }

    @Operation(summary = "获取游戏详情")
    @GetMapping("/detail")
    public Result<Game> getGameDetail(@RequestParam Long gameId) {
        Game game = gameService.getById(gameId);
        return game == null ? Result.error("游戏不存在") : Result.success(game);
    }
}