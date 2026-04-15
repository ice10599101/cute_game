package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.*;
import com.ice.cute_game.mapper.TaskMapper;
import com.ice.cute_game.mapper.UserTaskRecordMapper;
import com.ice.cute_game.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TaskServiceImpl extends ServiceImpl<TaskMapper, Task> implements TaskService {

    @Autowired
    private UserTaskRecordMapper recordMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private UserStatisticsService userStatisticsService;

    @Autowired
    private CoinService coinService;
    @Override
    public Result<List<Map<String, Object>>> getTaskListWithStatus(Long userId) {
        // 1. 查出所有任务配置，如果没有就自动初始化
        List<Task> allTasks = this.list();
        if (allTasks == null || allTasks.isEmpty()) {
            initializeTasks();
            allTasks = this.list();
        }
        
        LocalDate today = LocalDate.now();

        // 2. 查出用户今天完成的任务记录
        List<UserTaskRecord> todayRecords = recordMapper.selectList(
                new LambdaQueryWrapper<UserTaskRecord>()
                        .eq(UserTaskRecord::getUserId, userId)
                        .eq(UserTaskRecord::getCompletedDate, today)
        );

        // 3. 提取今天已完成的任务 ID 集合，方便快速判断
        List<Long> completedTaskIds = new ArrayList<>();
        for (UserTaskRecord record : todayRecords) {
            completedTaskIds.add(record.getTaskId());
        }

        // 4. 组装结果
        List<Map<String, Object>> result = new ArrayList<>();
        for (Task task : allTasks) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", task.getId());
            map.put("title", task.getTitle());
            map.put("description", task.getDescription());
            map.put("rewardCoins", task.getRewardCoins());
            map.put("taskType", task.getTaskType());
            map.put("conditionCode", task.getConditionCode());
            map.put("icon", task.getIcon());
            map.put("targetCount", task.getTargetCount());
            map.put("achievementGroup", task.getAchievementGroup());
            map.put("groupIndex", task.getGroupIndex());
            map.put("isCompleted", completedTaskIds.contains(task.getId()));
            result.add(map);
        }

        return Result.success(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> triggerTask(Long userId, String conditionCode) {
        return triggerTask(userId, conditionCode, null, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> triggerTask(Long userId, String conditionCode, Long targetId, String targetType) {
        // 1. 查找对应的任务配置
        Task task = this.lambdaQuery().eq(Task::getConditionCode, conditionCode).one();
        
        // 2. 如果没有找到任务配置，为 publish_post 提供默认处理
        if (task == null) {
            if ("publish_post".equals(conditionCode)) {
                // 默认发布动态奖励 20 金币
                int rewardCoins = 20;
                coinService.addCoinRecord(userId, rewardCoins, "publish_post", "发布动态奖励");
                Map<String, Object> res = new HashMap<>();
                res.put("rewardCoins", rewardCoins);
                return Result.success(res);
            }
            return Result.error("未找到对应的任务配置");
        }

        LocalDate today = LocalDate.now();

        // 3. 检查今天是否已经完成过该任务
        Long count = recordMapper.selectCount(
                new LambdaQueryWrapper<UserTaskRecord>()
                        .eq(UserTaskRecord::getUserId, userId)
                        .eq(UserTaskRecord::getTaskId, task.getId())
                        .eq(UserTaskRecord::getCompletedDate, today)
        );

        if (count > 0) return Result.error("今天已经完成过该任务啦！");

        // 4. 记录任务完成状态
        UserTaskRecord record = new UserTaskRecord();
        record.setUserId(userId);
        record.setTaskId(task.getId());
        record.setCompletedDate(today);
        record.setCreatedAt(LocalDateTime.now());
        recordMapper.insert(record);

        // 5. 发放金币奖励并记录
        if (task.getRewardCoins() != null && task.getRewardCoins() > 0) {
            String recordType = task.getConditionCode();
            String recordDesc = task.getTitle() + "奖励";
            coinService.addCoinRecord(userId, task.getRewardCoins(), recordType, recordDesc);
        }

        // 6. 更新统计数据 - 对于评论点赞任务，传递目标ID防止重复计数
        if ("comment_like".equals(conditionCode)) {
            userStatisticsService.incrementCommentsLikes(userId, targetId, targetType);
        } else if ("publish_post".equals(conditionCode)) {
            userStatisticsService.incrementPosts(userId);
        }

        Map<String, Object> res = new HashMap<>();
        res.put("rewardCoins", task.getRewardCoins());
        return Result.success(res);
    }
    @Override
    public Result<Map<String, Object>> getSignInStatus(Long userId) {
        User user = userService.getById(userId);
        if (user == null) return Result.error("用户异常");

        int days = user.getSignInDays() == null ? 0 : user.getSignInDays();
        boolean todaySigned = false;

        if (user.getLastSignInTime() != null) {
            LocalDate lastDate = user.getLastSignInTime().toLocalDate();
            LocalDate today = LocalDate.now();

            if (lastDate.isEqual(today)) {
                todaySigned = true; // 今天已经签到过了
            } else if (lastDate.isBefore(today.minusDays(1))) {
                days = 0; // 昨天没签到，断签了，天数重置为0
            }
        }

        Map<String, Object> res = new HashMap<>();
        res.put("days", days);
        res.put("todaySigned", todaySigned);
        return Result.success(res);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Map<String, Object>> signIn(Long userId) {
        User user = userService.getById(userId);

        if (user.getLastSignInTime() != null && user.getLastSignInTime().toLocalDate().isEqual(LocalDate.now())) {
            return Result.error("今天已经签到过啦，明天再来吧！");
        }

        int currentDays = user.getSignInDays() == null ? 0 : user.getSignInDays();
        if (user.getLastSignInTime() != null && user.getLastSignInTime().toLocalDate().isBefore(LocalDate.now().minusDays(1))) {
            currentDays = 0;
        }

        int newDays = (currentDays >= 7) ? 1 : currentDays + 1;
        int rewardCoins = (newDays == 7) ? 100 : (newDays * 10);

        user.setSignInDays(newDays);
        user.setLastSignInTime(LocalDateTime.now());
        userService.updateById(user);

        coinService.addCoinRecord(userId, rewardCoins, "sign_in", "每日签到奖励");
        userStatisticsService.updateConsecutiveSignInDays(userId, newDays);
        
        // 同时完成每日签到任务
        Task dailySignInTask = this.lambdaQuery().eq(Task::getConditionCode, "daily_signin").one();
        if (dailySignInTask != null) {
            LocalDate today = LocalDate.now();
            Long count = recordMapper.selectCount(
                    new LambdaQueryWrapper<UserTaskRecord>()
                            .eq(UserTaskRecord::getUserId, userId)
                            .eq(UserTaskRecord::getTaskId, dailySignInTask.getId())
                            .eq(UserTaskRecord::getCompletedDate, today)
            );

            if (count == 0) {
                UserTaskRecord record = new UserTaskRecord();
                record.setUserId(userId);
                record.setTaskId(dailySignInTask.getId());
                record.setCompletedDate(today);
                record.setCreatedAt(LocalDateTime.now());
                recordMapper.insert(record);
                
                // 不重复发放金币，因为签到已经发放过了
            }
        }

        Map<String, Object> res = new HashMap<>();
        res.put("rewardCoins", rewardCoins);
        res.put("days", newDays);
        return Result.success(res);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Map<String, Object>> claimReward(Long userId, Long taskId) {
        Task task = this.getById(taskId);
        if (task == null) {
            return Result.error("任务不存在");
        }

        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<UserTaskRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserTaskRecord::getUserId, userId);
        queryWrapper.eq(UserTaskRecord::getTaskId, taskId);
        queryWrapper.eq(UserTaskRecord::getCompletedDate, today);
        UserTaskRecord record = recordMapper.selectOne(queryWrapper);
        if (record == null) {
            return Result.error("任务尚未完成，无法领取奖励");
        }
        if (record.getRewardClaimed() != null && record.getRewardClaimed()) {
            return Result.error("奖励已领取，请勿重复操作");
        }

        record.setRewardClaimed(true);
        recordMapper.updateById(record);

        Map<String, Object> res = new HashMap<>();
        res.put("rewardCoins", task.getRewardCoins() != null ? task.getRewardCoins() : 0);
        res.put("taskId", taskId);
        return Result.success(res);
    }

    @Override
    public Result<Map<String, Object>> getTaskProgress(Long userId) {
        Map<String, Object> result = new HashMap<>();
        
        Result<UserStatistics> statsResult = userStatisticsService.getUserStatistics(userId);
        UserStatistics stats = statsResult != null ? statsResult.getData() : null;
        if (stats == null) {
            userStatisticsService.initializeUserStatistics(userId);
            stats = userStatisticsService.getUserStatistics(userId).getData();
        }
        result.put("statistics", stats);
        
        List<Task> allTasks = this.list();
        if (allTasks == null || allTasks.isEmpty()) {
            initializeTasks();
            allTasks = this.list();
        }
        result.put("tasks", allTasks);
        
        return Result.success(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<List<Map<String, Object>>> initializeTasks() {
        this.remove(new LambdaQueryWrapper<>());
        
        List<Task> tasks = new ArrayList<>();
        
        Task task1 = new Task();
        task1.setTitle("每日签到");
        task1.setDescription("完成每日签到");
        task1.setRewardCoins(10);
        task1.setTaskType("daily");
        task1.setConditionCode("daily_signin");
        task1.setIcon("📅");
        tasks.add(task1);
        
        Task task2 = new Task();
        task2.setTitle("发布动态");
        task2.setDescription("发布一条动态");
        task2.setRewardCoins(20);
        task2.setTaskType("daily");
        task2.setConditionCode("publish_post");
        task2.setIcon("📝");
        tasks.add(task2);
        
        Task task3 = new Task();
        task3.setTitle("评论点赞");
        task3.setDescription("评论或点赞一次");
        task3.setRewardCoins(5);
        task3.setTaskType("daily");
        task3.setConditionCode("comment_like");
        task3.setIcon("👍");
        tasks.add(task3);
        
        Task task4 = new Task();
        task4.setTitle("签到达人 I");
        task4.setDescription("连续签到7天");
        task4.setRewardCoins(100);
        task4.setTaskType("achievement");
        task4.setConditionCode("signin_7");
        task4.setIcon("🏆");
        task4.setTargetCount(7);
        task4.setAchievementGroup("signin");
        task4.setGroupIndex(1);
        tasks.add(task4);
        
        Task task5 = new Task();
        task5.setTitle("签到达人 II");
        task5.setDescription("连续签到15天");
        task5.setRewardCoins(200);
        task5.setTaskType("achievement");
        task5.setConditionCode("signin_15");
        task5.setIcon("🏆");
        task5.setTargetCount(15);
        task5.setAchievementGroup("signin");
        task5.setGroupIndex(2);
        tasks.add(task5);
        
        Task task6 = new Task();
        task6.setTitle("签到达人 III");
        task6.setDescription("连续签到30天");
        task6.setRewardCoins(500);
        task6.setTaskType("achievement");
        task6.setConditionCode("signin_30");
        task6.setIcon("🏆");
        task6.setTargetCount(30);
        task6.setAchievementGroup("signin");
        task6.setGroupIndex(3);
        tasks.add(task6);
        
        Task task7 = new Task();
        task7.setTitle("社交明星 I");
        task7.setDescription("累计发布20条动态");
        task7.setRewardCoins(80);
        task7.setTaskType("achievement");
        task7.setConditionCode("posts_20");
        task7.setIcon("⭐");
        task7.setTargetCount(20);
        task7.setAchievementGroup("posts");
        task7.setGroupIndex(1);
        tasks.add(task7);
        
        Task task8 = new Task();
        task8.setTitle("社交明星 II");
        task8.setDescription("累计发布50条动态");
        task8.setRewardCoins(200);
        task8.setTaskType("achievement");
        task8.setConditionCode("posts_50");
        task8.setIcon("⭐");
        task8.setTargetCount(50);
        task8.setAchievementGroup("posts");
        task8.setGroupIndex(2);
        tasks.add(task8);
        
        Task task9 = new Task();
        task9.setTitle("社交明星 III");
        task9.setDescription("累计发布80条动态");
        task9.setRewardCoins(400);
        task9.setTaskType("achievement");
        task9.setConditionCode("posts_80");
        task9.setIcon("⭐");
        task9.setTargetCount(80);
        task9.setAchievementGroup("posts");
        task9.setGroupIndex(3);
        tasks.add(task9);
        
        Task task10 = new Task();
        task10.setTitle("热心村民 I");
        task10.setDescription("累计评论或点赞30次");
        task10.setRewardCoins(60);
        task10.setTaskType("achievement");
        task10.setConditionCode("interaction_30");
        task10.setIcon("❤️");
        task10.setTargetCount(30);
        task10.setAchievementGroup("interaction");
        task10.setGroupIndex(1);
        tasks.add(task10);
        
        Task task11 = new Task();
        task11.setTitle("热心村民 II");
        task11.setDescription("累计评论或点赞60次");
        task11.setRewardCoins(150);
        task11.setTaskType("achievement");
        task11.setConditionCode("interaction_60");
        task11.setIcon("❤️");
        task11.setTargetCount(60);
        task11.setAchievementGroup("interaction");
        task11.setGroupIndex(2);
        tasks.add(task11);
        
        Task task12 = new Task();
        task12.setTitle("热心村民 III");
        task12.setDescription("累计评论或点赞90次");
        task12.setRewardCoins(300);
        task12.setTaskType("achievement");
        task12.setConditionCode("interaction_90");
        task12.setIcon("❤️");
        task12.setTargetCount(90);
        task12.setAchievementGroup("interaction");
        task12.setGroupIndex(3);
        tasks.add(task12);
        
        Task task13 = new Task();
        task13.setTitle("任务完成者 I");
        task13.setDescription("累计完成20个日常任务");
        task13.setRewardCoins(100);
        task13.setTaskType("achievement");
        task13.setConditionCode("tasks_20");
        task13.setIcon("✅");
        task13.setTargetCount(20);
        task13.setAchievementGroup("tasks");
        task13.setGroupIndex(1);
        tasks.add(task13);
        
        Task task14 = new Task();
        task14.setTitle("任务完成者 II");
        task14.setDescription("累计完成40个日常任务");
        task14.setRewardCoins(250);
        task14.setTaskType("achievement");
        task14.setConditionCode("tasks_40");
        task14.setIcon("✅");
        task14.setTargetCount(40);
        task14.setAchievementGroup("tasks");
        task14.setGroupIndex(2);
        tasks.add(task14);
        
        Task task15 = new Task();
        task15.setTitle("任务完成者 III");
        task15.setDescription("累计完成60个日常任务");
        task15.setRewardCoins(500);
        task15.setTaskType("achievement");
        task15.setConditionCode("tasks_60");
        task15.setIcon("✅");
        task15.setTargetCount(60);
        task15.setAchievementGroup("tasks");
        task15.setGroupIndex(3);
        tasks.add(task15);
        
        this.saveBatch(tasks);
        
        List<Map<String, Object>> result = new ArrayList<>();
        for (Task task : tasks) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", task.getId());
            map.put("title", task.getTitle());
            result.add(map);
        }
        
        return Result.success(result);
    }
}