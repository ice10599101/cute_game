package com.ice.cute_game.service.impl;

import com.ice.cute_game.entity.LoginDTO;
import com.ice.cute_game.entity.RegisterDTO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.TokenVO;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.service.AuthService;
import com.ice.cute_game.service.UserService;
import com.ice.cute_game.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> register(RegisterDTO dto) {
        boolean usernameExists = userService.lambdaQuery()
                .eq(User::getUsername, dto.getUsername())
                .exists();
        if (usernameExists) {
            return Result.error("这个用户名已经被其他小萌友占用啦！换一个吧~");
        }

        if (dto.getEmail() != null && !dto.getEmail().isBlank()) {
            boolean emailExists = userService.lambdaQuery()
                    .eq(User::getEmail, dto.getEmail())
                    .exists();
            if (emailExists) {
                return Result.error("这个邮箱已经注册过账号了哦！");
            }
        }

        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));

        user.setNickname(dto.getNickname() != null ? dto.getNickname() : "萌新玩家");
        user.setEmail(dto.getEmail());
        user.setGender(dto.getGender() != null ? dto.getGender() : 0);
        user.setRegion(dto.getRegion());
        user.setJob(dto.getJob());
        user.setSignature(dto.getSignature() != null ? dto.getSignature() : "这个人很懒，什么都没写~");
        user.setAvatar("default-avatar.png");
        user.setRole(0);
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());

        try {
            if (dto.getBirthday() != null && !dto.getBirthday().isBlank()) {
                user.setBirthday(LocalDate.parse(dto.getBirthday()));
            }
        } catch (Exception e) {
            return Result.error("生日格式不对哦，请按照 yyyy-MM-dd 填写");
        }

        boolean saveSuccess = userService.save(user);
        if (saveSuccess) {
            return Result.success("欢迎加入萌友小镇！注册成功啦！");
        } else {
            return Result.error("服务器开小差了，注册失败，请稍后再试");
        }
    }

    @Override
    public Result<TokenVO> login(LoginDTO dto) {
        User user = userService.lambdaQuery()
                .eq(User::getUsername, dto.getUsername())
                .one();

        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            return Result.error("账号或密码不对哦！");
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            return Result.error("您的账号因违规已被关入小黑屋，请联系管理员！");
        }

        String accessToken = jwtUtils.generateToken(user.getUsername(), user.getId());
        String refreshToken = jwtUtils.generateRefreshToken(user.getUsername(), user.getId());

        TokenVO tokenVO = new TokenVO(
                accessToken,
                refreshToken,
                jwtUtils.getExpirationTime(),
                jwtUtils.getRefreshExpirationTime()
        );

        return Result.success(tokenVO);
    }

    @Override
    public Result<TokenVO> refreshToken(String refreshToken) {
        try {
            if (!jwtUtils.isRefreshToken(refreshToken)) {
                return Result.error("无效的刷新令牌！");
            }

            Claims claims = jwtUtils.parseToken(refreshToken);
            Long userId = claims.get("userId", Long.class);
            String username = claims.getSubject();

            User user = userService.getById(userId);
            if (user == null) {
                return Result.error("用户不存在！");
            }

            if (user.getStatus() != null && user.getStatus() == 0) {
                return Result.error("您的账号因违规已被关入小黑屋，请联系管理员！");
            }

            String newAccessToken = jwtUtils.generateToken(username, userId);
            String newRefreshToken = jwtUtils.generateRefreshToken(username, userId);

            TokenVO tokenVO = new TokenVO(
                    newAccessToken,
                    newRefreshToken,
                    jwtUtils.getExpirationTime(),
                    jwtUtils.getRefreshExpirationTime()
            );

            return Result.success(tokenVO);
        } catch (Exception e) {
            return Result.error("刷新令牌已过期，请重新登录！");
        }
    }
}