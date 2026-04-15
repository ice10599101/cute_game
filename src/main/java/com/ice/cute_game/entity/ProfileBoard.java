package com.ice.cute_game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("profile_board")
public class ProfileBoard {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long ownerId;    // 被留言的主页主人 ID
    private Long leaverId;   // 留言者的 ID
    private String content;  // 留言内容
    private LocalDateTime createdAt;
}