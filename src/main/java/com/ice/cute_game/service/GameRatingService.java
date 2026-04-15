package com.ice.cute_game.service;

import com.ice.cute_game.entity.GameRating;
import com.ice.cute_game.entity.Result;

import java.util.List;
import java.util.Map;

public interface GameRatingService {
    
    Result<?> rateGame(Long userId, Long gameId, Integer rating, String comment);
    
    Result<Boolean> checkCanRate(Long userId, Long gameId);
    
    Result<GameRating> getUserRating(Long userId, Long gameId);
    
    Result<Map<String, Object>> getGameRatingStats(Long gameId);
    
    Result<List<Map<String, Object>>> getGameRatings(Long gameId, int page, int size);
}
