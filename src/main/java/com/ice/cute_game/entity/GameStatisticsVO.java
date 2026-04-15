package com.ice.cute_game.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class GameStatisticsVO {
    private Long gameId;
    private String gameName;
    private String gameIcon;
    private Long totalPlays;
    private Long totalPlayers;
    private Long totalPlayTime;
    private BigDecimal avgScore;
    private Integer todayPlays;
    private Integer weekPlays;
    private Integer rank;
}
