package com.ice.cute_game.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ice.cute_game.entity.GameRating;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface GameRatingMapper extends BaseMapper<GameRating> {
    
    @Select("SELECT gr.*, u.nickname, u.avatar FROM game_rating gr " +
            "LEFT JOIN user u ON gr.user_id = u.id " +
            "WHERE gr.game_id = #{gameId} " +
            "ORDER BY gr.created_at DESC " +
            "LIMIT #{offset}, #{limit}")
    List<Map<String, Object>> findRatingsWithUser(@Param("gameId") Long gameId, 
                                                    @Param("offset") int offset, 
                                                    @Param("limit") int limit);
    
    @Select("SELECT AVG(rating) as avgRating, COUNT(*) as totalRatings FROM game_rating WHERE game_id = #{gameId}")
    Map<String, Object> getRatingStats(@Param("gameId") Long gameId);
}
