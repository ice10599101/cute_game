package com.ice.cute_game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("competition")
public class Competition {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;          // 比赛名称
    private String description;    // 比赛规则描述
    private LocalDateTime startTime; // 比赛开始时间
    private LocalDateTime endTime;   // 比赛结束时间
    private Integer rewardCoins;   // 冠军奖励金币
    private Integer status;        // 状态: 0-未开始, 1-进行中, 2-已结算
    private LocalDateTime createdAt;
}