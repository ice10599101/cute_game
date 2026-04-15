package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ice.cute_game.entity.Game;
import com.ice.cute_game.entity.GameScore;
import com.ice.cute_game.entity.GameStatisticsVO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.mapper.GameScoreMapper;
import com.ice.cute_game.service.GameService;
import com.ice.cute_game.service.GameStatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class GameStatisticsServiceImpl implements GameStatisticsService {

    @Autowired
    private GameScoreMapper gameScoreMapper;

    @Autowired
    private GameService gameService;

    @Override
    public Result<List<GameStatisticsVO>> getGameHotList(String type) {
        List<Game> games = gameService.getAllGames();
        List<GameStatisticsVO> statistics = new ArrayList<>();

        for (Game game : games) {
            GameStatisticsVO vo = calculateGameStatistics(game.getId(), game);
            statistics.add(vo);
        }

        if ("today".equals(type)) {
            statistics.sort((a, b) -> b.getTodayPlays().compareTo(a.getTodayPlays()));
        } else if ("week".equals(type)) {
            statistics.sort((a, b) -> b.getWeekPlays().compareTo(a.getWeekPlays()));
        } else {
            statistics.sort((a, b) -> b.getTotalPlays().compareTo(a.getTotalPlays()));
        }

        for (int i = 0; i < statistics.size(); i++) {
            statistics.get(i).setRank(i + 1);
        }

        return Result.success(statistics);
    }

    @Override
    public Result<Map<String, Object>> getGameOverview() {
        Map<String, Object> overview = new HashMap<>();

        List<Game> games = gameService.getAllGames();
        List<GameStatisticsVO> statistics = games.stream()
                .map(game -> calculateGameStatistics(game.getId(), game))
                .collect(Collectors.toList());

        long totalPlays = statistics.stream().mapToLong(GameStatisticsVO::getTotalPlays).sum();
        long totalPlayers = statistics.stream()
                .mapToLong(GameStatisticsVO::getTotalPlayers)
                .distinct()
                .count();
        long totalPlayTime = statistics.stream().mapToLong(GameStatisticsVO::getTotalPlayTime).sum();
        int todayPlays = statistics.stream().mapToInt(GameStatisticsVO::getTodayPlays).sum();

        overview.put("totalGames", games.size());
        overview.put("totalPlays", totalPlays);
        overview.put("totalPlayers", totalPlayers);
        overview.put("totalPlayTime", formatPlayTime(totalPlayTime));
        overview.put("todayPlays", todayPlays);

        statistics.sort((a, b) -> b.getTotalPlays().compareTo(a.getTotalPlays()));
        overview.put("topGames", statistics.stream().limit(5).collect(Collectors.toList()));

        return Result.success(overview);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> recordGamePlay(Long gameId, Long userId, Integer playTime, Integer score) {
        GameScore gameScore = new GameScore();
        gameScore.setUserId(userId);
        gameScore.setGameCode(String.valueOf(gameId));
        gameScore.setScore(score != null ? score.doubleValue() : 0.0);
        gameScore.setPlayTime(playTime != null ? playTime : 0);
        gameScore.setCreatedAt(LocalDateTime.now());
        gameScoreMapper.insert(gameScore);

        return Result.success();
    }

    private GameStatisticsVO calculateGameStatistics(Long gameId, Game game) {
        GameStatisticsVO vo = new GameStatisticsVO();
        vo.setGameId(gameId);
        vo.setGameName(game.getName());
        vo.setGameIcon(game.getIcon());

        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime weekStart = today.minusDays(6).atStartOfDay();

        String gameCode = String.valueOf(gameId);

        LambdaQueryWrapper<GameScore> totalQuery = new LambdaQueryWrapper<>();
        totalQuery.eq(GameScore::getGameCode, gameCode);
        List<GameScore> totalRecords = gameScoreMapper.selectList(totalQuery);

        vo.setTotalPlays((long) totalRecords.size());
        vo.setTotalPlayers(totalRecords.stream().map(GameScore::getUserId).distinct().count());
        vo.setTotalPlayTime(totalRecords.stream().mapToLong(r -> r.getPlayTime() != null ? r.getPlayTime() : 0).sum());

        if (!totalRecords.isEmpty()) {
            double avgScore = totalRecords.stream()
                    .mapToDouble(r -> r.getScore() != null ? r.getScore() : 0)
                    .average()
                    .orElse(0);
            vo.setAvgScore(BigDecimal.valueOf(avgScore).setScale(2, RoundingMode.HALF_UP));
        } else {
            vo.setAvgScore(BigDecimal.ZERO);
        }

        LambdaQueryWrapper<GameScore> todayQuery = new LambdaQueryWrapper<>();
        todayQuery.eq(GameScore::getGameCode, gameCode);
        todayQuery.ge(GameScore::getCreatedAt, todayStart);
        vo.setTodayPlays(Math.toIntExact(gameScoreMapper.selectCount(todayQuery)));

        LambdaQueryWrapper<GameScore> weekQuery = new LambdaQueryWrapper<>();
        weekQuery.eq(GameScore::getGameCode, gameCode);
        weekQuery.ge(GameScore::getCreatedAt, weekStart);
        vo.setWeekPlays(Math.toIntExact(gameScoreMapper.selectCount(weekQuery)));

        return vo;
    }

    private String formatPlayTime(long seconds) {
        if (seconds < 60) {
            return seconds + "秒";
        } else if (seconds < 3600) {
            return (seconds / 60) + "分钟";
        } else {
            long hours = seconds / 3600;
            long minutes = (seconds % 3600) / 60;
            return hours + "小时" + minutes + "分钟";
        }
    }
}
