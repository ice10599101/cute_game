package com.ice.cute_game.service;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ice.cute_game.entity.Achievement;
import com.ice.cute_game.entity.Result;

import java.util.List;

public interface AchievementService extends IService<Achievement> {
    Result<?> unlockAchievement(Long userId, Long achievementId);
    /** 获取用户的成就列表 */
    Result<List<Achievement>> getMyAchievements(Long userId);
}