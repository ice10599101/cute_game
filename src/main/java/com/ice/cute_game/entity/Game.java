package com.ice.cute_game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("game")
public class Game {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;        // 游戏名称
    private String icon;        // 游戏图标 (emoji 或图片路径)
    private String description; // 游戏描述
    private String category;    // 游戏分类


    private Integer playCount;

    private Double rating;      // 评分
    private Integer status;      // 状态 (0:下架, 1:上架)
    private LocalDateTime createdAt;
}