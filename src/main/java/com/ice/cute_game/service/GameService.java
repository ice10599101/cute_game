package com.ice.cute_game.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ice.cute_game.entity.Game;
import com.ice.cute_game.entity.Result;
import java.util.List;

public interface GameService extends IService<Game> {
    Result<List<Game>> getActiveGames();
    List<Game> getAllGames();
}