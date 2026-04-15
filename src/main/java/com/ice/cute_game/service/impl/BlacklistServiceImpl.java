package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ice.cute_game.entity.Blacklist;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.mapper.BlacklistMapper;
import com.ice.cute_game.service.BlacklistService;
import com.ice.cute_game.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class BlacklistServiceImpl implements BlacklistService {

    @Autowired
    private BlacklistMapper blacklistMapper;

    @Autowired
    private UserService userService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> addToBlacklist(Long userId, Long blockedUserId) {
        if (userId.equals(blockedUserId)) {
            return Result.error("不能拉黑自己~");
        }

        User user = userService.getById(blockedUserId);
        if (user == null) {
            return Result.error("用户不存在~");
        }

        LambdaQueryWrapper<Blacklist> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Blacklist::getUserId, userId);
        queryWrapper.eq(Blacklist::getBlockedUserId, blockedUserId);
        Blacklist existing = blacklistMapper.selectOne(queryWrapper);

        if (existing != null) {
            return Result.error("已经在黑名单中了~");
        }

        Blacklist blacklist = new Blacklist();
        blacklist.setUserId(userId);
        blacklist.setBlockedUserId(blockedUserId);
        blacklist.setCreatedAt(LocalDateTime.now());
        blacklistMapper.insert(blacklist);

        return Result.success("已加入黑名单~");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> removeFromBlacklist(Long userId, Long blockedUserId) {
        LambdaQueryWrapper<Blacklist> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Blacklist::getUserId, userId);
        queryWrapper.eq(Blacklist::getBlockedUserId, blockedUserId);
        blacklistMapper.delete(queryWrapper);

        return Result.success("已从黑名单移除~");
    }

    @Override
    public Result<List<User>> getBlacklist(Long userId) {
        LambdaQueryWrapper<Blacklist> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Blacklist::getUserId, userId);
        queryWrapper.orderByDesc(Blacklist::getCreatedAt);
        List<Blacklist> blacklist = blacklistMapper.selectList(queryWrapper);

        List<User> result = new ArrayList<>();
        for (Blacklist item : blacklist) {
            User user = userService.getById(item.getBlockedUserId());
            if (user != null) {
                result.add(user);
            }
        }

        return Result.success(result);
    }

    @Override
    public boolean isBlocked(Long userId, Long targetUserId) {
        if (userId == null || targetUserId == null) {
            return false;
        }

        LambdaQueryWrapper<Blacklist> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Blacklist::getUserId, targetUserId);
        queryWrapper.eq(Blacklist::getBlockedUserId, userId);
        return blacklistMapper.selectCount(queryWrapper) > 0;
    }
}
