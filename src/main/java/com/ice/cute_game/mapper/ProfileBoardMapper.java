package com.ice.cute_game.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ice.cute_game.entity.ProfileBoard;
import com.ice.cute_game.entity.PublicBoardVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface ProfileBoardMapper extends BaseMapper<ProfileBoard> {


    @Select("SELECT b.id, b.content, b.created_at as createdAt, u.nickname, u.username, u.avatar " +
            "FROM profile_board b " +
            "LEFT JOIN user u ON b.leaver_id = u.id " +
            "WHERE b.is_public = 1 " +
            "ORDER BY b.created_at DESC LIMIT #{limit}")
    List<PublicBoardVO> selectLatestPublicMessages(int limit);
}