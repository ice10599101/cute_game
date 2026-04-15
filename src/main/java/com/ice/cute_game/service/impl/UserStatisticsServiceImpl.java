package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.LikeRecord;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.UserStatistics;
import com.ice.cute_game.mapper.LikeRecordMapper;
import com.ice.cute_game.mapper.UserStatisticsMapper;
import com.ice.cute_game.service.UserStatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class UserStatisticsServiceImpl extends ServiceImpl<UserStatisticsMapper, UserStatistics> implements UserStatisticsService {

    @Autowired
    private LikeRecordMapper likeRecordMapper;

    @Override
    public Result<UserStatistics> getUserStatistics(Long userId) {
        UserStatistics stats = this.lambdaQuery()
                .eq(UserStatistics::getUserId, userId)
                .one();
        if (stats == null) {
            initializeUserStatistics(userId);
            stats = this.lambdaQuery()
                    .eq(UserStatistics::getUserId, userId)
                    .one();
        }
        return Result.success(stats);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> incrementPosts(Long userId) {
        UserStatistics stats = getOrCreateStats(userId);
        stats.setTotalPosts((stats.getTotalPosts() == null ? 0 : stats.getTotalPosts()) + 1);
        this.updateById(stats);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> incrementCommentsLikes(Long userId) {
        UserStatistics stats = getOrCreateStats(userId);
        stats.setTotalCommentsLikes((stats.getTotalCommentsLikes() == null ? 0 : stats.getTotalCommentsLikes()) + 1);
        this.updateById(stats);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> incrementCommentsLikes(Long userId, Long targetId, String targetType) {
        boolean shouldUpdate = true;
        
        if (targetId != null && targetType != null) {
            LambdaQueryWrapper<LikeRecord> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(LikeRecord::getUserId, userId);
            queryWrapper.eq(LikeRecord::getTargetId, targetId);
            queryWrapper.eq(LikeRecord::getTargetType, targetType);
            
            Long count = likeRecordMapper.selectCount(queryWrapper);
            if (count > 0) {
                shouldUpdate = false;
            } else {
                LikeRecord record = new LikeRecord();
                record.setUserId(userId);
                record.setTargetId(targetId);
                record.setTargetType(targetType);
                record.setCreatedAt(LocalDateTime.now());
                likeRecordMapper.insert(record);
            }
        }
        
        if (shouldUpdate) {
            UserStatistics stats = getOrCreateStats(userId);
            stats.setTotalCommentsLikes((stats.getTotalCommentsLikes() == null ? 0 : stats.getTotalCommentsLikes()) + 1);
            this.updateById(stats);
        }
        
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> incrementTasksCompleted(Long userId) {
        UserStatistics stats = getOrCreateStats(userId);
        stats.setTotalTasksCompleted((stats.getTotalTasksCompleted() == null ? 0 : stats.getTotalTasksCompleted()) + 1);
        this.updateById(stats);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> updateConsecutiveSignInDays(Long userId, Integer days) {
        UserStatistics stats = getOrCreateStats(userId);
        stats.setConsecutiveSignInDays(days);
        if (days > (stats.getMaxConsecutiveSignInDays() == null ? 0 : stats.getMaxConsecutiveSignInDays())) {
            stats.setMaxConsecutiveSignInDays(days);
        }
        this.updateById(stats);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> initializeUserStatistics(Long userId) {
        UserStatistics existing = this.lambdaQuery()
                .eq(UserStatistics::getUserId, userId)
                .one();
        if (existing != null) {
            return Result.success();
        }
        
        UserStatistics stats = new UserStatistics();
        stats.setUserId(userId);
        stats.setTotalPosts(0);
        stats.setTotalCommentsLikes(0);
        stats.setTotalTasksCompleted(0);
        stats.setConsecutiveSignInDays(0);
        stats.setMaxConsecutiveSignInDays(0);
        this.save(stats);
        return Result.success();
    }

    private UserStatistics getOrCreateStats(Long userId) {
        UserStatistics stats = this.lambdaQuery()
                .eq(UserStatistics::getUserId, userId)
                .one();
        if (stats == null) {
            initializeUserStatistics(userId);
            stats = this.lambdaQuery()
                    .eq(UserStatistics::getUserId, userId)
                    .one();
        }
        return stats;
    }
}
