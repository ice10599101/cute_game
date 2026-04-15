package com.ice.cute_game.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.Task;

import java.util.List;
import java.util.Map;

public interface TaskService extends IService<Task> {
    /** 核心引擎：触发任务完成逻辑 */
    Result<?> triggerTask(Long userId, String conditionCode);
    Result<?> triggerTask(Long userId, String conditionCode, Long targetId, String targetType);
    /** 获取包含完成状态的任务列表 */
    Result<List<Map<String, Object>>> getTaskListWithStatus(Long userId);
    Result<Map<String, Object>> getSignInStatus(Long userId);
    Result<Map<String, Object>> signIn(Long userId);
    Result<Map<String, Object>> claimReward(Long userId, Long taskId);
    Result<Map<String, Object>> getTaskProgress(Long userId);
    Result<List<Map<String, Object>>> initializeTasks();
}