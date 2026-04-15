package com.ice.cute_game.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.UserStatistics;

public interface UserStatisticsService extends IService<UserStatistics> {
    Result<UserStatistics> getUserStatistics(Long userId);
    Result<?> incrementPosts(Long userId);
    Result<?> incrementCommentsLikes(Long userId);
    Result<?> incrementCommentsLikes(Long userId, Long targetId, String targetType);
    Result<?> incrementTasksCompleted(Long userId);
    Result<?> updateConsecutiveSignInDays(Long userId, Integer days);
    Result<?> initializeUserStatistics(Long userId);
}
