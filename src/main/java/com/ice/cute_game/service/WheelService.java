package com.ice.cute_game.service;

import com.ice.cute_game.entity.Result;

import java.util.Map;

public interface WheelService {
    Result<Map<String, Object>> getWheelInfo(Long userId);
    Result<Map<String, Object>> spinFree(Long userId);
    Result<Map<String, Object>> spinCoin(Long userId);
}
