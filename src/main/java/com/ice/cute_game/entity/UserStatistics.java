package com.ice.cute_game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("user_statistics")
public class UserStatistics {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Integer totalPosts;
    private Integer totalCommentsLikes;
    private Integer totalTasksCompleted;
    private Integer consecutiveSignInDays;
    private Integer maxConsecutiveSignInDays;
}
