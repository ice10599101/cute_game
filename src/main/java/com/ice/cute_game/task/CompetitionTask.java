package com.ice.cute_game.task;

import com.ice.cute_game.service.CompetitionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class CompetitionTask {

    @Autowired
    private CompetitionService competitionService;

    // 每隔 1 分钟执行一次巡逻，查找并结算已结束的比赛
    @Scheduled(cron = "0 */1 * * * ?")
    public void checkAndSettleCompetitions() {
        competitionService.settleEndedCompetitions();
    }
}