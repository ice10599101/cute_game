package com.ice.cute_game.service.impl;

import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.SignInRecord;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.mapper.SignInRecordMapper;
import com.ice.cute_game.service.EntertainmentService;
import com.ice.cute_game.service.TaskService;
import com.ice.cute_game.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Service
public class EntertainmentServiceImpl implements EntertainmentService {

    @Autowired
    private SignInRecordMapper signInRecordMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private com.ice.cute_game.service.CoinService coinService;

    @Autowired
    private TaskService taskService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Map<String, Object>> signIn(Long userId) {
        return taskService.signIn(userId);
    }

    @Override
    public Result<Map<String, Object>> getMyWallet(Long userId) {
        User user = userService.getById(userId);
        LocalDate today = LocalDate.now();

        // 检查今日是否签到
        Long count = signInRecordMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SignInRecord>()
                        .eq(SignInRecord::getUserId, userId)
                        .eq(SignInRecord::getSignDate, today)
                        .eq(SignInRecord::getType, "sign_in")
        );

        Map<String, Object> wallet = new HashMap<>();
        wallet.put("coins", user.getCoins() == null ? 0 : user.getCoins());
        wallet.put("todaySigned", count > 0);
        return Result.success(wallet);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Map<String, Object>> lottery(Long userId) {
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在！");
        }

        // 1. 检查今天是否已经领取过锦囊
        LocalDate today = LocalDate.now();
        Long count = signInRecordMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SignInRecord>()
                        .eq(SignInRecord::getUserId, userId)
                        .eq(SignInRecord::getSignDate, today)
                        .eq(SignInRecord::getType, "lottery")
        );

        if (count > 0) {
            return Result.error("今天已经领取过锦囊了，明天再来吧！");
        }

        // 2. 生成随机奖励 (10-100金币)
        int rewardCoins = (int) (Math.random() * 91) + 10;
        String phrase = "";

        if (rewardCoins >= 80) {
            phrase = "🎉 欧气爆棚！恭喜抽中 " + rewardCoins + " 金币超级大奖！";
        } else if (rewardCoins >= 50) {
            phrase = "✨ 运气不错！获得 " + rewardCoins + " 金币！";
        } else if (rewardCoins >= 30) {
            phrase = "😊 不错哦！获得 " + rewardCoins + " 金币！";
        } else {
            phrase = "🤝 恭喜！获得 " + rewardCoins + " 金币！";
        }

        // 3. 插入领取记录
        SignInRecord record = new SignInRecord();
        record.setUserId(userId);
        record.setSignDate(today);
        record.setCoinsEarned(rewardCoins);
        record.setType("lottery");
        signInRecordMapper.insert(record);

        // 4. 记录金币变动并更新用户金币
        coinService.addCoinRecord(userId, rewardCoins, "lottery", "今日锦囊奖励");

        // 5. 组装返回 (适配 HomeView 锦囊展示)
        Map<String, Object> result = new HashMap<>();
        result.put("reward", rewardCoins);
        result.put("phrase", phrase);
        result.put("totalCoins", userService.getById(userId).getCoins());
        return Result.success(result);
    }
}