package com.ice.cute_game.controller;

import com.ice.cute_game.entity.LoginDTO;
import com.ice.cute_game.entity.RegisterDTO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.TokenVO;
import com.ice.cute_game.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "身份认证", description = "负责萌友的注册与登录")
public class AuthController {

    @Autowired
    private AuthService authService;

    @Operation(summary = "用户注册", description = "创建一个新的小镇居民账号")
    @PostMapping("/register")
    public Result<?> register(@Valid @RequestBody RegisterDTO dto) {
        return authService.register(dto);
    }

    @Operation(summary = "用户登录", description = "输入账号密码换取通行证 Token")
    @PostMapping("/login")
    public Result<TokenVO> login(@Valid @RequestBody LoginDTO dto) {
        return authService.login(dto);
    }

    @Operation(summary = "刷新Token", description = "使用刷新令牌获取新的访问令牌")
    @PostMapping("/refresh")
    public Result<TokenVO> refreshToken(@RequestHeader("Refresh-Token") String refreshToken) {
        return authService.refreshToken(refreshToken);
    }
}