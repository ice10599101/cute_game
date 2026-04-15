package com.ice.cute_game.controller;

import com.ice.cute_game.entity.FavoriteVO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.UserFavoriteService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/favorite")
@Tag(name = "收藏夹", description = "统一管理用户对动态、游戏的收藏记录")
public class UserFavoriteController {

    @Autowired
    private UserFavoriteService favoriteService;

    @Operation(summary = "收藏/取消收藏", description = "重复调用会切换状态。type 推荐传 'post' 或 'game'")
    @PostMapping("/toggle")
    public Result<?> toggleFavorite(
            @RequestParam Long targetId,
            @RequestParam String type,
            HttpServletRequest request) {

        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return favoriteService.toggleFavorite(userId, targetId, type);
    }

    @Operation(summary = "获取我的收藏列表", description = "可传入 type 过滤，不传则返回全部收藏")
    @GetMapping("/my-list")
    public Result<List<FavoriteVO>> getMyFavorites(
            @Parameter(description = "可选过滤类型: post/game") @RequestParam(required = false) String type,
            HttpServletRequest request) {

        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return favoriteService.getMyFavorites(userId, type);
    }
}