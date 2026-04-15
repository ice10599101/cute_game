package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.entity.UserPublicProfileVO;
import com.ice.cute_game.entity.UserUpdateDTO;
import com.ice.cute_game.mapper.UserMapper;
import com.ice.cute_game.service.FileUploadService;
import com.ice.cute_game.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Autowired
    private FileUploadService fileUploadService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> updateProfile(Long userId, UserUpdateDTO dto) {
        User user = this.getById(userId);
        if (user == null) {
            return Result.error("找不到该萌友的信息");
        }

        if (dto.getNickname() != null) {
            if (dto.getNickname().length() > 30) {
                return Result.error("昵称长度不能超过30个字符");
            }
            user.setNickname(dto.getNickname());
        }
        if (dto.getGender() != null) user.setGender(dto.getGender());
        if (dto.getRegion() != null) {
            if (dto.getRegion().length() > 50) {
                return Result.error("地区长度不能超过50个字符");
            }
            user.setRegion(dto.getRegion());
        }
        if (dto.getJob() != null) {
            if (dto.getJob().length() > 50) {
                return Result.error("职业长度不能超过50个字符");
            }
            user.setJob(dto.getJob());
        }
        if (dto.getSignature() != null) {
            if (dto.getSignature().length() > 200) {
                return Result.error("签名长度不能超过200个字符");
            }
            user.setSignature(dto.getSignature());
        }
        if (dto.getAvatar() != null) user.setAvatar(dto.getAvatar());
        if (dto.getBirthday() != null && !dto.getBirthday().isBlank()) {
            user.setBirthday(LocalDate.parse(dto.getBirthday()));
        }
        if (dto.getEmail() != null) user.setEmail(dto.getEmail());

        this.updateById(user);
        return Result.success("资料更新成功！快去排行榜看看你的新面貌吧~");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> uploadAvatar(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.error("请选择一个可爱的头像上传哦！");
        }
        try {
            User oldUser = this.getById(userId);
            String oldAvatar = oldUser != null ? oldUser.getAvatar() : null;

            String avatarUrl = fileUploadService.uploadAvatar(file);
            this.lambdaUpdate()
                    .eq(User::getId, userId)
                    .set(User::getAvatar, avatarUrl)
                    .update();

            if (oldAvatar != null && oldAvatar.startsWith("http")) {
                fileUploadService.deleteFile(oldAvatar);
            }
            return Result.success(avatarUrl);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @Override
    public Result<UserPublicProfileVO> getUserPublicProfile(Long userId) {
        User user = this.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }

        UserPublicProfileVO vo = new UserPublicProfileVO();
        vo.setId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setUsername(user.getUsername());
        vo.setAvatar(user.getAvatar());
        vo.setGender(user.getGender());
        vo.setCreatedAt(user.getCreatedAt());
        vo.setBirthday(user.getBirthday());
        vo.setEmail(user.getEmail());
        vo.setRegion(user.getRegion());
        vo.setJob(user.getJob());
        vo.setSignature(user.getSignature());
        vo.setCoins(user.getCoins());
        vo.setSignInDays(user.getSignInDays());

        return Result.success(vo);
    }


}
