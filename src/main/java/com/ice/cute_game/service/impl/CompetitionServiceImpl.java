package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.Competition;
import com.ice.cute_game.entity.CompetitionRecord;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.mapper.CompetitionMapper;
import com.ice.cute_game.mapper.CompetitionRecordMapper;
import com.ice.cute_game.service.CompetitionService;
import com.ice.cute_game.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CompetitionServiceImpl extends ServiceImpl<CompetitionMapper, Competition> implements CompetitionService {

    @Autowired
    private CompetitionRecordMapper recordMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private com.ice.cute_game.service.CoinService coinService;

    @Override
    public Result<Competition> getActiveCompetition() {
        LocalDateTime now = LocalDateTime.now();
        Competition activeComp = this.lambdaQuery()
                .eq(Competition::getStatus, 1)
                .le(Competition::getStartTime, now)
                .ge(Competition::getEndTime, now)
                .last("LIMIT 1")
                .one();

        return Result.success(activeComp);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> registerCompetition(Long competitionId, Long userId) {
        // 1. 检查比赛是否存在且在进行中
        Competition comp = this.getById(competitionId);
        LocalDateTime now = LocalDateTime.now();
        if (comp == null || comp.getStatus() != 1 || now.isBefore(comp.getStartTime()) || now.isAfter(comp.getEndTime())) {
            return Result.error("报名失败：比赛未开启或已结束！");
        }

        // 2. 检查是否已经报名过
        Long count = recordMapper.selectCount(
                new LambdaQueryWrapper<CompetitionRecord>()
                        .eq(CompetitionRecord::getCompetitionId, competitionId)
                        .eq(CompetitionRecord::getUserId, userId)
        );
        if (count > 0) {
            return Result.error("您已经报名过这场比赛啦，快去创造好成绩吧！");
        }

        // 3. 扣除 10 金币报名费并记录
        Result<?> result = coinService.addCoinRecord(userId, -10, "competition_fee", "比赛报名费用");
        if (!result.getCode().equals(200)) {
            return Result.error("报名失败：金币不足 10 枚，快去签到赚取吧！");
        }

        // 4. 生成初始参赛记录 (分数为0)
        CompetitionRecord record = new CompetitionRecord();
        record.setCompetitionId(competitionId);
        record.setUserId(userId);
        record.setScore(0.0);
        record.setCreatedAt(now);
        record.setUpdatedAt(now);
        recordMapper.insert(record);

        return Result.success("报名成功！扣除 10 金币，祝您取得好成绩！");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> uploadCompetitionScore(Long competitionId, Long userId, Double score) {
        // 1. 检查比赛是否进行中
        Competition comp = this.getById(competitionId);
        LocalDateTime now = LocalDateTime.now();
        if (comp == null || comp.getStatus() != 1 || now.isAfter(comp.getEndTime())) {
            return Result.error("提交失败！比赛已结束。");
        }

        // 2. ✨ 核心鉴权：检查玩家是否已经报名！
        CompetitionRecord record = recordMapper.selectOne(
                new LambdaQueryWrapper<CompetitionRecord>()
                        .eq(CompetitionRecord::getCompetitionId, competitionId)
                        .eq(CompetitionRecord::getUserId, userId)
        );

        if (record == null) {
            return Result.error("您还没有报名这场比赛哦，请先支付 10 金币报名！");
        }

        // 3. 检查是否打破个人最高分
        if (score > record.getScore()) {
            record.setScore(score);
            record.setUpdatedAt(now);
            recordMapper.updateById(record);

            // 4. 同步到 Redis 刷新排行榜
            String redisKey = "competition:leaderboard:" + competitionId;
            redisTemplate.opsForZSet().add(redisKey, userId.toString(), score);
            return Result.success("太棒了！刷新了您在本场比赛的个人记录！");
        }

        return Result.success("成绩已提交，但未打破您的最高分哦。");
    }

    @Override
    public Result<List<Map<String, Object>>> getCompetitionLeaderboard(Long competitionId) {
        String redisKey = "competition:leaderboard:" + competitionId;
        Set<ZSetOperations.TypedTuple<String>> top50 =
                redisTemplate.opsForZSet().reverseRangeWithScores(redisKey, 0, 49);

        List<Map<String, Object>> result = new ArrayList<>();
        if (top50 == null || top50.isEmpty()) return Result.success(result);

        Set<Long> userIds = top50.stream()
                .map(t -> Long.parseLong(t.getValue()))
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty() ? Map.of() :
                userService.listByIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        int rank = 1;
        for (ZSetOperations.TypedTuple<String> tuple : top50) {
            Map<String, Object> map = new HashMap<>();
            String userIdStr = tuple.getValue();
            Long uid = Long.parseLong(userIdStr);

            User user = userMap.get(uid);
            map.put("userId", uid);
            map.put("rank", rank++);
            map.put("score", tuple.getScore());
            map.put("nickname", user != null ? user.getNickname() : "神秘玩家");
            map.put("avatar", user != null ? user.getAvatar() : "default-avatar.png");

            result.add(map);
        }
        return Result.success(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void settleEndedCompetitions() {
        LocalDateTime now = LocalDateTime.now();
        // 查找所有时间过了，但状态没改的比赛
        List<Competition> endedComps = this.lambdaQuery()
                .eq(Competition::getStatus, 1)
                .le(Competition::getEndTime, now)
                .list();

        if (endedComps.isEmpty()) return;

        for (Competition comp : endedComps) {
            String redisKey = "competition:leaderboard:" + comp.getId();
            // 获取前三名
            Set<ZSetOperations.TypedTuple<String>> top3 =
                    redisTemplate.opsForZSet().reverseRangeWithScores(redisKey, 0, 2);

            if (top3 != null && !top3.isEmpty()) {
                int rank = 1;
                for (ZSetOperations.TypedTuple<String> tuple : top3) {
                    Long userId = Long.parseLong(tuple.getValue());
                    int reward = 0;

                    // 奖金分配比例
                    if (rank == 1) reward = comp.getRewardCoins();
                    else if (rank == 2) reward = comp.getRewardCoins() / 2;
                    else if (rank == 3) reward = comp.getRewardCoins() / 5;

                    if (reward > 0) {
                        String rankText = rank == 1 ? "第一名" : rank == 2 ? "第二名" : "第三名";
                        coinService.addCoinRecord(userId, reward, "competition_reward", "比赛" + rankText + "奖励");
                    }
                    rank++;
                }
            }

            // 改状态
            comp.setStatus(2);
            this.updateById(comp);

            // 榜单保留 7 天
            redisTemplate.expire(redisKey, 7, java.util.concurrent.TimeUnit.DAYS);
            log.info("比赛 [{}] 结算完毕，奖金已派发！", comp.getTitle());
        }
    }
}
