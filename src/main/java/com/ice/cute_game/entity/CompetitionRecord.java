package com.ice.cute_game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("competition_record")
public class CompetitionRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long competitionId; // 关联的比赛ID
    private Long userId;        // 参赛用户ID
    private Double score;       // 比赛期间的最高分
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}