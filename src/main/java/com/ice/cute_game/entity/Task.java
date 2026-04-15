package com.ice.cute_game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("task")
public class Task {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String description;
    private Integer rewardCoins;
    private String taskType;      // daily, weekly, achievement
    private String conditionCode; // 核心埋点标识
    private String icon;
    private Integer targetCount;
    private String achievementGroup;
    private Integer groupIndex;
}
