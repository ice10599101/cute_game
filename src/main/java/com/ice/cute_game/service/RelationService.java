package com.ice.cute_game.service;

import com.ice.cute_game.entity.Result;
import java.util.List;
import java.util.Map;

public interface RelationService {
    Result<String> toggleFollow(Long currentUserId, Long targetUserId);
    Result<List<Map<String, Object>>> getFollowingList(Long userId);
    Result<List<Map<String, Object>>> getFollowersList(Long userId);
    Result<Map<String, Object>> getFollowStatus(Long currentUserId, Long targetUserId);
}