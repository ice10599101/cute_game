package com.ice.cute_game.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ice.cute_game.entity.Blog;
import com.ice.cute_game.entity.Competition;
import com.ice.cute_game.entity.Game;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "后台管理", description = "仅超级管理员可用")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @Operation(summary = "全站数据看板")
    @GetMapping("/dashboard")
    public Result<Map<String, Object>> getDashboardStats() {
        return adminService.getDashboardStats();
    }

    @Operation(summary = "用户管理 - 分页列表")
    @GetMapping("/users")
    public Result<Page<User>> getUserPage(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size) {
        return adminService.getUserPage(current, size);
    }

    @Operation(summary = "用户管理 - 封禁/解封")
    @PostMapping("/user/toggle-status")
    public Result<?> toggleUserStatus(@RequestParam Long targetUserId) {
        return adminService.toggleUserStatus(targetUserId);
    }

    @Operation(summary = "用户管理 - 编辑用户资料")
    @PutMapping("/user/update")
    public Result<?> updateUser(@RequestBody User user) {
        if (user.getId() == null) return Result.error("用户ID不能为空");
        return adminService.updateUser(user);
    }

    @Operation(summary = "内容管理 - 强制删除违规动态")
    @DeleteMapping("/post/{postId}")
    public Result<?> deletePostForce(@PathVariable Long postId) {
        return adminService.deletePostForce(postId);
    }

    @Operation(summary = "博客管理 - 分页列表")
    @GetMapping("/blogs")
    public Result<Page<Blog>> getBlogPage(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return adminService.getBlogPage(current, size, status, keyword);
    }

    @Operation(summary = "博客管理 - 上架/下架")
    @PostMapping("/blog/toggle-status")
    public Result<?> toggleBlogStatus(@RequestParam Long blogId, @RequestParam Integer status) {
        return adminService.toggleBlogStatus(blogId, status);
    }

    @Operation(summary = "博客管理 - 强制删除")
    @DeleteMapping("/blog/{blogId}")
    public Result<?> deleteBlogForce(@PathVariable Long blogId) {
        return adminService.deleteBlogForce(blogId);
    }

    @Operation(summary = "游戏管理 - 发布新游戏")
    @PostMapping("/game/publish")
    public Result<?> publishGame(@RequestBody Game game) {
        return adminService.publishGame(game);
    }

    @Operation(summary = "游戏管理 - 编辑游戏信息")
    @PutMapping("/game/update")
    public Result<?> updateGame(@RequestBody Game game) {
        return adminService.updateGame(game);
    }

    @Operation(summary = "游戏管理 - 删除游戏")
    @DeleteMapping("/game/{gameId}")
    public Result<?> deleteGame(@PathVariable Long gameId) {
        return adminService.deleteGame(gameId);
    }

    @Operation(summary = "赛事管理 - 发布限时比赛")
    @PostMapping("/competition/publish")
    public Result<?> publishCompetition(@RequestBody Competition competition) {
        return adminService.publishCompetition(competition);
    }

    @Operation(summary = "赛事管理 - 编辑赛事信息")
    @PutMapping("/competition/update")
    public Result<?> updateCompetition(@RequestBody Competition competition) {
        return adminService.updateCompetition(competition);
    }

    @Operation(summary = "赛事管理 - 删除赛事")
    @DeleteMapping("/competition/{competitionId}")
    public Result<?> deleteCompetition(@PathVariable Long competitionId) {
        return adminService.deleteCompetition(competitionId);
    }
}
