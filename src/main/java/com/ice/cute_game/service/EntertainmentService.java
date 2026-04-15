package com.ice.cute_game.service;

import com.ice.cute_game.entity.Result;
import java.util.Map;

public interface EntertainmentService {
    /**
     * 每日签到
     * 逻辑：关联 SignInRecord 表记录，并为用户增加随机奖励金币
     */
    Result<Map<String, Object>> signIn(Long userId);

    /**
     * 获取我的财富与状态信息
     * 逻辑：返回当前金币余额，并检查今日是否已签到
     */
    Result<Map<String, Object>> getMyWallet(Long userId);

    /**
     * 幸运抽奖 (今日锦囊)
     * 逻辑：消耗 10 金币进行概率抽奖，返回中奖结果与随机文案
     */
    Result<Map<String, Object>> lottery(Long userId);
}