package com.ice.cute_game.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ice.cute_game.entity.FavoriteVO;
import com.ice.cute_game.entity.UserFavorite;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserFavoriteMapper extends BaseMapper<UserFavorite> {
    
    @Select("SELECT f.*, " +
            "CASE f.type " +
            "  WHEN 'post' THEN p.title " +
            "  WHEN 'game' THEN g.name " +
            "END as targetName, " +
            "CASE f.type " +
            "  WHEN 'game' THEN g.icon " +
            "END as targetAvatar " +
            "FROM user_favorite f " +
            "LEFT JOIN post p ON f.target_id = p.id AND f.type = 'post' " +
            "LEFT JOIN game g ON f.target_id = g.id AND f.type = 'game' " +
            "WHERE f.user_id = #{userId} " +
            "ORDER BY f.created_at DESC")
    List<FavoriteVO> findFavoritesWithDetails(@Param("userId") Long userId);
    
    @Select("SELECT f.*, " +
            "CASE f.type " +
            "  WHEN 'post' THEN p.title " +
            "  WHEN 'game' THEN g.name " +
            "END as targetName, " +
            "CASE f.type " +
            "  WHEN 'game' THEN g.icon " +
            "END as targetAvatar " +
            "FROM user_favorite f " +
            "LEFT JOIN post p ON f.target_id = p.id AND f.type = 'post' " +
            "LEFT JOIN game g ON f.target_id = g.id AND f.type = 'game' " +
            "WHERE f.user_id = #{userId} AND f.type = #{type} " +
            "ORDER BY f.created_at DESC")
    List<FavoriteVO> findFavoritesByType(@Param("userId") Long userId, @Param("type") String type);
}