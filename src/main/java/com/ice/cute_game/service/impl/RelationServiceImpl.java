package com.ice.cute_game.service.impl;

import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.UserFollow;
import com.ice.cute_game.mapper.RelationMapper;
import com.ice.cute_game.service.RelationService;
import com.ice.cute_game.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class RelationServiceImpl implements RelationService {

    @Autowired
    private RelationMapper relationMapper;

    @Autowired
    private UserService userService;

    @Override
    public Result<String> toggleFollow(Long currentUserId, Long targetUserId) {
        if (currentUserId.equals(targetUserId)) return Result.error("不能关注自己哦！");
        if (userService.getById(targetUserId) == null) return Result.error("目标用户不存在！");

        Long count = relationMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowerId, currentUserId)
                        .eq(UserFollow::getFollowingId, targetUserId)
        );

        if (count > 0) {
            relationMapper.delete(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserFollow>()
                            .eq(UserFollow::getFollowerId, currentUserId)
                            .eq(UserFollow::getFollowingId, targetUserId)
            );
            return Result.success("已取消关注");
        } else {
            UserFollow userFollow = new UserFollow();
            userFollow.setFollowerId(currentUserId);
            userFollow.setFollowingId(targetUserId);
            relationMapper.insert(userFollow);
            return Result.success("关注成功！");
        }
    }

    @Override
    public Result<List<Map<String, Object>>> getFollowingList(Long userId) {
        return Result.success(relationMapper.getFollowingList(userId));
    }

    @Override
    public Result<List<Map<String, Object>>> getFollowersList(Long userId) {
        return Result.success(relationMapper.getFollowersList(userId));
    }

    @Override
    public Result<Map<String, Object>> getFollowStatus(Long currentUserId, Long targetUserId) {
        Map<String, Object> result = new java.util.HashMap<>();
        
        // 检查是否已关注
        Long count = relationMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowerId, currentUserId)
                        .eq(UserFollow::getFollowingId, targetUserId)
        );
        result.put("isFollowing", count > 0);
        
        // 获取关注数
        Long followingCount = relationMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowerId, targetUserId)
        );
        result.put("followingCount", followingCount);
        
        // 获取粉丝数
        Long followerCount = relationMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowingId, targetUserId)
        );
        result.put("followerCount", followerCount);
        
        return Result.success(result);
    }
}