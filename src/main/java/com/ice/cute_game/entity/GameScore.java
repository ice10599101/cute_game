package com.ice.cute_game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("game_score")
public class GameScore {

    @TableId(type = IdType.AUTO)
    private Long id;

    // 记录是哪个萌友打的分
    private Long userId;

    // 对应数据库的 game_code 字段，保存游戏 ID 字符串 (如 "1", "6")
    private String gameCode;


    private Double score;

    private Integer playTime;

    private LocalDateTime createdAt;
}