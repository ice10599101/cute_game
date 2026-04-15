package com.ice.cute_game.service;

import com.ice.cute_game.entity.GameStatisticsVO;
import com.ice.cute_game.entity.Result;

import java.util.List;
import java.util.Map;

public interface GameStatisticsService {
    Result<List<GameStatisticsVO>> getGameHotList(String type);
    Result<Map<String, Object>> getGameOverview();
    Result<?> recordGamePlay(Long gameId, Long userId, Integer playTime, Integer score);
}
