package com.ice.cute_game.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.entity.UserPublicProfileVO;
import com.ice.cute_game.entity.UserUpdateDTO;
import org.springframework.web.multipart.MultipartFile;

public interface UserService extends IService<User> {

    /**
     * 更新用户个人资料
     */
    Result<?> updateProfile(Long userId, UserUpdateDTO dto);

    /**
     * 上传并更新用户头像
     */
    Result<String> uploadAvatar(Long userId, MultipartFile file);

    /**
     * 获取用户公开信息
     */
    Result<UserPublicProfileVO> getUserPublicProfile(Long userId);

}