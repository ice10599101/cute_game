package com.ice.cute_game.service;

import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;

import java.util.List;

public interface BlacklistService {
    Result<?> addToBlacklist(Long userId, Long blockedUserId);
    Result<?> removeFromBlacklist(Long userId, Long blockedUserId);
    Result<List<User>> getBlacklist(Long userId);
    boolean isBlocked(Long userId, Long targetUserId);
}
