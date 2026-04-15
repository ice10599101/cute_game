package com.ice.cute_game.service;
import com.ice.cute_game.entity.Result;
import java.util.List;
import java.util.Map;

public interface GameScoreService {
    // 🌟 新增 gameId 参数
    Result<?> uploadScore(Long userId, Long gameId, Double score);
    Result<List<Map<String, Object>>> getLeaderboard(Long gameId, String type);
    Result<Map<String, Object>> getMyRank(Long userId, Long gameId, String type);
}