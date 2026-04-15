package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.Game;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.mapper.GameMapper;
import com.ice.cute_game.service.GameService;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class GameServiceImpl extends ServiceImpl<GameMapper, Game> implements GameService {
    @Override
    public Result<List<Game>> getActiveGames() {
        // 只查询上架状态的游戏
        List<Game> games = this.lambdaQuery().eq(Game::getStatus, 1).orderByDesc(Game::getCreatedAt).list();
        return Result.success(games);
    }

    @Override
    public List<Game> getAllGames() {
        return this.lambdaQuery().list();
    }
}