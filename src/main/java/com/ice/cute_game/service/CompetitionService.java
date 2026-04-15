package com.ice.cute_game.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ice.cute_game.entity.Competition;
import com.ice.cute_game.entity.Result;

import java.util.List;
import java.util.Map;

public interface CompetitionService extends IService<Competition> {

    /**
     * 获取当前正在进行中的比赛
     */
    Result<Competition> getActiveCompetition();

    /**
     * 报名参赛 (扣除 10 金币)
     */
    Result<?> registerCompetition(Long competitionId, Long userId);

    /**
     * 上传比赛分数 (必须先报名，且只更新最高分)
     */
    Result<?> uploadCompetitionScore(Long competitionId, Long userId, Double score);

    /**
     * 获取指定比赛的实时排行榜
     */
    Result<List<Map<String, Object>>> getCompetitionLeaderboard(Long competitionId);

    /**
     * 结算已结束的比赛并派发奖金 (供定时任务调用)
     */
    void settleEndedCompetitions();
}