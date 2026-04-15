package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.ProfileBoard;
import com.ice.cute_game.entity.PublicBoardVO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.mapper.ProfileBoardMapper;
import com.ice.cute_game.service.ProfileBoardService;
import com.ice.cute_game.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProfileBoardServiceImpl extends ServiceImpl<ProfileBoardMapper, ProfileBoard> implements ProfileBoardService {

    @Autowired
    private UserService userService;



    @Override
    public Result<?> leaveMessage(Long ownerId, Long leaverId, String content) {
        if (userService.getById(ownerId) == null) return Result.error("目标用户不存在");

        ProfileBoard board = new ProfileBoard();
        board.setOwnerId(ownerId);
        board.setLeaverId(leaverId);
        board.setContent(content);
        board.setCreatedAt(LocalDateTime.now());
        this.save(board);
        return Result.success("留言成功！");
    }

    @Override
    public Result<List<Map<String, Object>>> getBoardMessages(Long ownerId) {
        List<ProfileBoard> messages = this.lambdaQuery()
                .eq(ProfileBoard::getOwnerId, ownerId)
                .orderByDesc(ProfileBoard::getCreatedAt)
                .list();

        Set<Long> leaverIds = messages.stream()
                .map(ProfileBoard::getLeaverId)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = leaverIds.isEmpty() ? Map.of() :
                userService.listByIds(leaverIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        List<Map<String, Object>> result = new ArrayList<>();
        for (ProfileBoard msg : messages) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", msg.getId());
            map.put("content", msg.getContent());
            map.put("createdAt", msg.getCreatedAt());
            map.put("leaverId", msg.getLeaverId());

            User leaver = userMap.get(msg.getLeaverId());
            if (leaver != null) {
                map.put("leaverNickname", leaver.getNickname());
                map.put("leaverAvatar", leaver.getAvatar());
            }
            result.add(map);
        }
        return Result.success(result);
    }

    @Override
    public Result<?> deleteMessage(Long messageId, Long currentUserId) {
        ProfileBoard msg = this.getById(messageId);
        if (msg == null) return Result.error("留言不存在");
        // 只有留言的主人，或者写留言的人可以删除
        if (!msg.getOwnerId().equals(currentUserId) && !msg.getLeaverId().equals(currentUserId)) {
            return Result.error("无权删除这条留言");
        }
        this.removeById(messageId);
        return Result.success("留言已删除");
    }



    @Override
    public List<PublicBoardVO> getLatestPublicMessages(int limit) {
        // 调用 Mapper 层的自定义 SQL 进行关联查询
        return baseMapper.selectLatestPublicMessages(limit);
    }
}