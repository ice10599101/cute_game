package com.ice.cute_game.service;

import com.ice.cute_game.entity.LoginDTO;
import com.ice.cute_game.entity.RegisterDTO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.TokenVO;

public interface AuthService {

    Result<?> register(RegisterDTO dto);

    Result<TokenVO> login(LoginDTO dto);

    Result<TokenVO> refreshToken(String refreshToken);
}