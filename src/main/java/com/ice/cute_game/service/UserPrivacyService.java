package com.ice.cute_game.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ice.cute_game.entity.PrivacyUpdateDTO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.UserPrivacy;
import com.ice.cute_game.entity.UserPublicProfileVO;

import java.util.Map;

public interface UserPrivacyService extends IService<UserPrivacy> {

    /**
     * 获取指定用户的公开资料（已按隐私设置过滤）
     * @param userId 要查看的用户ID
     * @return 过滤后的公开资料
     */
    Result<UserPublicProfileVO> getPublicProfile(Long userId);

    /**
     * 获取当前用户的隐私设置
     * @param userId 当前登录用户ID
     * @return 隐私设置
     */
    Result<UserPrivacy> getMyPrivacy(Long userId);

    Result<Map<String, Integer>> getPublicPrivacy(Long userId);

    Result<Map<String, Object>> getPublicStats(Long userId);

    Result<?> updatePrivacy(Long userId, PrivacyUpdateDTO dto);

    /**
     * 判断某用户是否开放了某个模块（供其他 Service 调用）
     * @param userId 用户ID
     * @param fieldName 隐私字段名（如 "showPosts"、"showGameScore" 等）
     * @return true=公开, false=私密
     */
    boolean isFieldVisible(Long userId, String fieldName);
}
