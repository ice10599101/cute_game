package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ice.cute_game.entity.GameScore;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.mapper.GameScoreMapper;
import com.ice.cute_game.service.GameScoreService;
import com.ice.cute_game.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.WeekFields;
import java.util.*;

@Slf4j
@Service
public class GameScoreServiceImpl implements GameScoreService {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private UserService userService;

    @Autowired
    private GameScoreMapper gameScoreMapper;

    private String getRedisKey(Long gameId, String type) {
        LocalDate now = LocalDate.now();
        String base = "game:" + gameId + ":leaderboard:";
        switch (type.toLowerCase()) {
            case "week":
                int week = now.get(WeekFields.ISO.weekOfWeekBasedYear());
                return base + "week:" + now.getYear() + "-" + week;
            case "month":
                return base + "month:" + YearMonth.now().toString();
            case "all":
            default:
                return base + "all";
        }
    }

    @Override
    public Result<?> uploadScore(Long userId, Long gameId, Double score) {
        String userIdStr = userId.toString();
        boolean anyRecordBroken = false;
        String[] keysToUpdate = {getRedisKey(gameId, "all"), getRedisKey(gameId, "week"), getRedisKey(gameId, "month")};

        // 1. 存入 Redis 排行榜缓存
        for (String key : keysToUpdate) {
            Double currentScore = redisTemplate.opsForZSet().score(key, userIdStr);
            if (currentScore == null || score > currentScore) {
                redisTemplate.opsForZSet().add(key, userIdStr, score);
                anyRecordBroken = true; // 只要有任何一个榜单的记录被打破，就设为 true
                if (!key.endsWith("all")) {
                    redisTemplate.expire(key, 35, java.util.concurrent.TimeUnit.DAYS);
                }
            }
        }

        // 2. 存入 MySQL 底层数据库
        try {
            // 🌟 只有当这次分数打破了历史记录，才往数据库存.防止重复刷数据
            if (anyRecordBroken) {
                GameScore gameScoreRecord = new GameScore();
                gameScoreRecord.setUserId(userId);
                gameScoreRecord.setGameCode(gameId.toString());
                gameScoreRecord.setScore(score);
                gameScoreRecord.setCreatedAt(LocalDateTime.now());
                gameScoreMapper.insert(gameScoreRecord);
            }
        } catch (Exception e) {
            log.error("写入 MySQL 严重失败: {}", e.getMessage());
        }

        return anyRecordBroken ? Result.success("打破了该游戏的历史记录！") : Result.success("分数已上传！");
    }

    @Override
    public Result<List<Map<String, Object>>> getLeaderboard(Long gameId, String type) {
        String targetKey = getRedisKey(gameId, type);
        Set<ZSetOperations.TypedTuple<String>> top10 = redisTemplate.opsForZSet().reverseRangeWithScores(targetKey, 0, 9);

        // 如果 Redis 是空的（刚重启），去 MySQL 里兜底拉取数据
        if (top10 == null || top10.isEmpty()) {
            syncRedisFromMySql(gameId);
            top10 = redisTemplate.opsForZSet().reverseRangeWithScores(targetKey, 0, 9);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        if (top10 == null || top10.isEmpty()) return Result.success(result);

        int rank = 1;
        for (ZSetOperations.TypedTuple<String> tuple : top10) {
            Map<String, Object> map = new HashMap<>();
            String userIdStr = tuple.getValue();
            User user = userService.getById(Long.parseLong(userIdStr));
            map.put("userId", Long.parseLong(userIdStr));
            map.put("rank", rank++);
            map.put("score", tuple.getScore());
            map.put("nickname", user != null ? user.getNickname() : "神秘玩家");
            map.put("avatar", user != null ? user.getAvatar() : "default-avatar.png");
            result.add(map);
        }
        return Result.success(result);
    }

    @Override
    public Result<Map<String, Object>> getMyRank(Long userId, Long gameId, String type) {
        String targetKey = getRedisKey(gameId, type);
        Double myScore = redisTemplate.opsForZSet().score(targetKey, userId.toString());

        if (myScore == null) {
            syncRedisFromMySql(gameId);
            myScore = redisTemplate.opsForZSet().score(targetKey, userId.toString());
        }

        Long myRank = redisTemplate.opsForZSet().reverseRank(targetKey, userId.toString());

        Map<String, Object> myInfo = new HashMap<>();
        myInfo.put("score", myScore != null ? myScore : 0);
        myInfo.put("rank", myRank != null ? myRank + 1 : "暂无排名");
        return Result.success(myInfo);
    }

    // 辅助方法：从 MySQL 读取旧数据刷入 Redis
    private void syncRedisFromMySql(Long gameId) {
        try {
            QueryWrapper<GameScore> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("game_code", gameId.toString());
            List<GameScore> allScores = gameScoreMapper.selectList(queryWrapper);

            if (allScores != null && !allScores.isEmpty()) {
                String allKey = getRedisKey(gameId, "all");
                for (GameScore record : allScores) {
                    Double currentScore = redisTemplate.opsForZSet().score(allKey, record.getUserId().toString());
                    if (currentScore == null || record.getScore() > currentScore) {
                        redisTemplate.opsForZSet().add(allKey, record.getUserId().toString(), record.getScore());
                    }
                }
                log.info("成功从 MySQL 同步了 {} 条历史记录到 Redis 榜单", allScores.size());
            }
        } catch (Exception e) {
            log.error("同步数据到 Redis 失败: {}", e.getMessage());
        }
    }
}
