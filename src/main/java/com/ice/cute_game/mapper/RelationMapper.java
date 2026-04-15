package com.ice.cute_game.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ice.cute_game.entity.UserFollow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface RelationMapper extends BaseMapper<UserFollow> {

    // 查我的关注
    @Select("SELECT u.id, u.nickname, u.avatar, u.job, uf.created_at AS follow_time " +
            "FROM user_follow uf JOIN user u ON uf.following_id = u.id " +
            "WHERE uf.follower_id = #{userId} ORDER BY uf.created_at DESC")
    List<Map<String, Object>> getFollowingList(@Param("userId") Long userId);

    // 查我的粉丝
    @Select("SELECT u.id, u.nickname, u.avatar, u.job, uf.created_at AS follow_time " +
            "FROM user_follow uf JOIN user u ON uf.follower_id = u.id " +
            "WHERE uf.following_id = #{userId} ORDER BY uf.created_at DESC")
    List<Map<String, Object>> getFollowersList(@Param("userId") Long userId);
}