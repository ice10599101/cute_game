package com.ice.cute_game.controller;

import com.ice.cute_game.annotation.RequireAdmin;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.TaskService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/task")
@Tag(name = "任务中心", description = "每日任务触发与奖励发放")
public class TaskController {

    @Autowired
    private TaskService taskService;
    @Operation(summary = "获取任务大厅列表(含完成状态)")
    @GetMapping("/list")
    public Result<List<Map<String, Object>>> getTaskList(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        return taskService.getTaskListWithStatus(userId != null ? userId : -1L);
    }

    @Operation(summary = "触发并完成任务", description = "传入动作代码，如: publish_post")
    @PostMapping("/trigger")
    public Result<?> triggerTask(@RequestParam String conditionCode,
                                  @RequestParam(required = false) Long targetId,
                                  @RequestParam(required = false) String targetType,
                                  HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return taskService.triggerTask(userId, conditionCode, targetId, targetType);
    }
    @Operation(summary = "获取今日签到状态")
    @GetMapping("/signin-status")
    public Result<Map<String, Object>> getSignInStatus(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return taskService.getSignInStatus(userId);
    }

    @Operation(summary = "执行每日签到")
    @PostMapping("/sign-in")
    public Result<Map<String, Object>> signIn(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return taskService.signIn(userId);
    }

    @Operation(summary = "手动领取任务奖励")
    @PostMapping("/claim")
    public Result<Map<String, Object>> claimReward(@RequestParam Long taskId, HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return taskService.claimReward(userId, taskId);
    }

    @Operation(summary = "获取任务进度和统计")
    @GetMapping("/progress")
    public Result<Map<String, Object>> getTaskProgress(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return taskService.getTaskProgress(userId);
    }

    @Operation(summary = "初始化任务数据")
    @RequireAdmin
    @PostMapping("/initialize")
    public Result<List<Map<String, Object>>> initializeTasks() {
        return taskService.initializeTasks();
    }
}