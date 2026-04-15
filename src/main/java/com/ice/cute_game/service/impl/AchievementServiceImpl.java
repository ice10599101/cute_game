package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.Achievement;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.entity.UserAchievement;
import com.ice.cute_game.mapper.AchievementMapper;
import com.ice.cute_game.mapper.UserAchievementMapper;
import com.ice.cute_game.service.AchievementService;
import com.ice.cute_game.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AchievementServiceImpl extends ServiceImpl<AchievementMapper, Achievement> implements AchievementService {

    @Autowired
    private UserAchievementMapper userAchievementMapper;
    @Autowired
    private UserService userService;
    @Autowired
    private com.ice.cute_game.service.CoinService coinService;

    @Override
    public Result<List<Achievement>> getMyAchievements(Long userId) {
        // 先查出用户解锁了哪些成就 ID
        List<UserAchievement> userRecords = userAchievementMapper.selectList(
                new LambdaQueryWrapper<UserAchievement>().eq(UserAchievement::getUserId, userId)
        );

        if (userRecords.isEmpty()) {
            return Result.success(new ArrayList<>());
        }

        // 提取 ID 列表
        List<Long> achievementIds = new ArrayList<>();
        for (UserAchievement record : userRecords) {
            achievementIds.add(record.getAchievementId());
        }

        // 根据 ID 列表查询成就详情
        List<Achievement> achievements = this.listByIds(achievementIds);
        return Result.success(achievements);
    }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> unlockAchievement(Long userId, Long achievementId) {
        Achievement achievement = this.getById(achievementId);
        if (achievement == null) return Result.error("成就配置不存在");

        Long count = userAchievementMapper.selectCount(
                new LambdaQueryWrapper<UserAchievement>()
                        .eq(UserAchievement::getUserId, userId)
                        .eq(UserAchievement::getAchievementId, achievementId)
        );
        if (count > 0) return Result.error("您已经拥有该成就，无需重复解锁！");

        UserAchievement record = new UserAchievement();
        record.setUserId(userId);
        record.setAchievementId(achievementId);
        record.setCreatedAt(LocalDateTime.now());
        userAchievementMapper.insert(record);

        if (achievement.getRewardCoins() != null && achievement.getRewardCoins() > 0) {
            coinService.addCoinRecord(userId, achievement.getRewardCoins(), "achievement", "成就解锁奖励：" + achievement.getName());
        }

        return Result.success("恭喜解锁成就：[" + achievement.getName() + "]！获得 " + achievement.getRewardCoins() + " 金币！");
    }
}