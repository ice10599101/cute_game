package com.ice.cute_game.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ice.cute_game.entity.ProfileBoard;
import com.ice.cute_game.entity.PublicBoardVO;
import com.ice.cute_game.entity.Result;
import java.util.List;
import java.util.Map;

public interface ProfileBoardService extends IService<ProfileBoard> {

    // 你原有的接口
    Result<?> leaveMessage(Long ownerId, Long leaverId, String content);
    Result<List<Map<String, Object>>> getBoardMessages(Long ownerId);
    Result<?> deleteMessage(Long messageId, Long currentUserId);

    /**
     * 获取全站最新的公开留言（用于首页速递）
     */
    List<PublicBoardVO> getLatestPublicMessages(int limit);
}