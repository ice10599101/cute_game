package com.ice.cute_game.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ice.cute_game.entity.Game;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface GameMapper extends BaseMapper<Game> {
}