package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.*;
import com.ice.cute_game.mapper.GameRatingMapper;
import com.ice.cute_game.mapper.GameScoreMapper;
import com.ice.cute_game.service.GameRatingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Slf4j
@Service
public class GameRatingServiceImpl extends ServiceImpl<GameRatingMapper, GameRating> implements GameRatingService {

    @Autowired
    private GameRatingMapper gameRatingMapper;
    
    @Autowired
    private GameScoreMapper gameScoreMapper;
    
    @Autowired
    private StringRedisTemplate redisTemplate;
    
    private static final String RATING_STATS_KEY_PREFIX = "game:rating:stats:";
    private static final long CACHE_EXPIRE_HOURS = 1;
    
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Result<?> rateGame(Long userId, Long gameId, Integer rating, String comment) {
        if (rating < 1 || rating > 5) {
            return Result.error("评分必须在1-5之间");
        }
        
        Result<Boolean> canRateResult = checkCanRate(userId, gameId);
        if (!canRateResult.getData()) {
            return Result.error("您还没有玩过这个游戏，玩完一把再来评分吧~");
        }
        
        LambdaQueryWrapper<GameRating> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(GameRating::getUserId, userId)
                   .eq(GameRating::getGameId, gameId);
        GameRating existingRating = this.getOne(queryWrapper);
        
        if (existingRating != null) {
            existingRating.setRating(rating);
            existingRating.setComment(comment);
            existingRating.setUpdatedAt(LocalDateTime.now());
            this.updateById(existingRating);
            clearRatingCache(gameId);
            return Result.success("评分已更新");
        }
        
        GameRating gameRating = new GameRating();
        gameRating.setUserId(userId);
        gameRating.setGameId(gameId);
        gameRating.setRating(rating);
        gameRating.setComment(comment);
        gameRating.setCreatedAt(LocalDateTime.now());
        gameRating.setUpdatedAt(LocalDateTime.now());
        this.save(gameRating);
        
        clearRatingCache(gameId);
        
        return Result.success("评分成功");
    }
    
    private void clearRatingCache(Long gameId) {
        String cacheKey = RATING_STATS_KEY_PREFIX + gameId;
        redisTemplate.delete(cacheKey);
    }

    @Override
    public Result<Boolean> checkCanRate(Long userId, Long gameId) {
        LambdaQueryWrapper<GameScore> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(GameScore::getUserId, userId)
                   .eq(GameScore::getGameCode, gameId.toString());
        
        long count = gameScoreMapper.selectCount(queryWrapper);
        return Result.success(count > 0);
    }

    @Override
    public Result<GameRating> getUserRating(Long userId, Long gameId) {
        LambdaQueryWrapper<GameRating> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(GameRating::getUserId, userId)
                   .eq(GameRating::getGameId, gameId);
        GameRating rating = this.getOne(queryWrapper);
        return Result.success(rating);
    }

    @Override
    public Result<Map<String, Object>> getGameRatingStats(Long gameId) {
        String cacheKey = RATING_STATS_KEY_PREFIX + gameId;
        
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null && !cached.isEmpty()) {
                Map<String, Object> stats = objectMapper.readValue(cached, new TypeReference<Map<String, Object>>() {});
                if (stats != null) {
                    return Result.success(stats);
                }
            }
        } catch (Exception e) {
            log.error("解析评分缓存失败: {}", e.getMessage());
        }
        
        Map<String, Object> stats = gameRatingMapper.getRatingStats(gameId);
        
        if (stats != null) {
            try {
                String jsonStr = objectMapper.writeValueAsString(stats);
                redisTemplate.opsForValue().set(cacheKey, jsonStr, CACHE_EXPIRE_HOURS, TimeUnit.HOURS);
            } catch (Exception e) {
                log.error("写入评分缓存失败: {}", e.getMessage());
            }
        }
        
        return Result.success(stats);
    }

    @Override
    public Result<List<Map<String, Object>>> getGameRatings(Long gameId, int page, int size) {
        int offset = (page - 1) * size;
        List<Map<String, Object>> ratings = gameRatingMapper.findRatingsWithUser(gameId, offset, size);
        return Result.success(ratings);
    }
}
