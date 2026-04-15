package com.ice.cute_game.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ice.cute_game.entity.Mention;
import com.ice.cute_game.entity.MentionVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface MentionMapper extends BaseMapper<Mention> {
    
    @Select("SELECT m.*, u.nickname as mentionerName, u.avatar as mentionerAvatar, " +
            "p.title as postTitle, c.content as commentContent " +
            "FROM mention m " +
            "LEFT JOIN user u ON m.user_id = u.id " +
            "LEFT JOIN post p ON m.post_id = p.id " +
            "LEFT JOIN comment c ON m.comment_id = c.id " +
            "WHERE m.mentioned_user_id = #{userId} " +
            "ORDER BY m.created_at DESC " +
            "LIMIT #{offset}, #{limit}")
    List<MentionVO> findMentionNotifications(@Param("userId") Long userId, 
                                              @Param("offset") int offset, 
                                              @Param("limit") int limit);
    
    @Select("SELECT COUNT(*) FROM mention WHERE mentioned_user_id = #{userId} AND is_read = false")
    int countUnread(@Param("userId") Long userId);
}
