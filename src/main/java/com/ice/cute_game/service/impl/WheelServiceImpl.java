package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.SignInRecord;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.mapper.SignInRecordMapper;
import com.ice.cute_game.service.CoinService;
import com.ice.cute_game.service.UserService;
import com.ice.cute_game.service.WheelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class WheelServiceImpl implements WheelService {

    @Autowired
    private SignInRecordMapper signInRecordMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private CoinService coinService;

    private static final int MAX_FREE_SPINS = 1;
    private static final int MAX_COIN_SPINS = 3;
    private static final int COIN_SPIN_COST = 50;

    @Override
    public Result<Map<String, Object>> getWheelInfo(Long userId) {
        LocalDate today = LocalDate.now();

        LambdaQueryWrapper<SignInRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SignInRecord::getUserId, userId);
        queryWrapper.eq(SignInRecord::getSignDate, today);
        queryWrapper.in(SignInRecord::getType, "wheel_free", "wheel_coin");

        long totalSpins = signInRecordMapper.selectCount(queryWrapper);

        LambdaQueryWrapper<SignInRecord> freeQueryWrapper = new LambdaQueryWrapper<>();
        freeQueryWrapper.eq(SignInRecord::getUserId, userId);
        freeQueryWrapper.eq(SignInRecord::getSignDate, today);
        freeQueryWrapper.eq(SignInRecord::getType, "wheel_free");
        long freeSpins = signInRecordMapper.selectCount(freeQueryWrapper);

        LambdaQueryWrapper<SignInRecord> coinQueryWrapper = new LambdaQueryWrapper<>();
        coinQueryWrapper.eq(SignInRecord::getUserId, userId);
        coinQueryWrapper.eq(SignInRecord::getSignDate, today);
        coinQueryWrapper.eq(SignInRecord::getType, "wheel_coin");
        long coinSpins = signInRecordMapper.selectCount(coinQueryWrapper);

        User user = userService.getById(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("freeSpinsLeft", MAX_FREE_SPINS - freeSpins);
        result.put("coinSpinsLeft", MAX_COIN_SPINS - coinSpins);
        result.put("userCoins", user != null && user.getCoins() != null ? user.getCoins() : 0);

        return Result.success(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Map<String, Object>> spinFree(Long userId) {
        LocalDate today = LocalDate.now();

        LambdaQueryWrapper<SignInRecord> freeQueryWrapper = new LambdaQueryWrapper<>();
        freeQueryWrapper.eq(SignInRecord::getUserId, userId);
        freeQueryWrapper.eq(SignInRecord::getSignDate, today);
        freeQueryWrapper.eq(SignInRecord::getType, "wheel_free");
        long freeSpins = signInRecordMapper.selectCount(freeQueryWrapper);

        if (freeSpins >= MAX_FREE_SPINS) {
            return Result.error("今日免费抽奖次数已用完~");
        }

        LambdaQueryWrapper<SignInRecord> coinQueryWrapper = new LambdaQueryWrapper<>();
        coinQueryWrapper.eq(SignInRecord::getUserId, userId);
        coinQueryWrapper.eq(SignInRecord::getSignDate, today);
        coinQueryWrapper.eq(SignInRecord::getType, "wheel_coin");
        long coinSpins = signInRecordMapper.selectCount(coinQueryWrapper);

        int prizeIndex = getRandomPrizeIndex();
        Map<String, Object> prize = getPrizeByIndex(prizeIndex);

        SignInRecord record = new SignInRecord();
        record.setUserId(userId);
        record.setSignDate(today);
        record.setCoinsEarned((Integer) prize.get("coins"));
        record.setType("wheel_free");
        signInRecordMapper.insert(record);

        if ((Integer) prize.get("coins") > 0) {
            coinService.addCoinRecord(userId, (Integer) prize.get("coins"), "INCOME", "幸运转盘-" + prize.get("name"));
        }

        Map<String, Object> result = new HashMap<>();
        result.put("prizeIndex", prizeIndex);
        result.put("prize", prize);
        result.put("freeSpinsLeft", MAX_FREE_SPINS - freeSpins - 1);
        result.put("coinSpinsLeft", MAX_COIN_SPINS - coinSpins);

        User user = userService.getById(userId);
        result.put("userCoins", user != null && user.getCoins() != null ? user.getCoins() : 0);

        return Result.success(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Map<String, Object>> spinCoin(Long userId) {
        LocalDate today = LocalDate.now();

        User user = userService.getById(userId);
        if (user == null || user.getCoins() == null || user.getCoins() < COIN_SPIN_COST) {
            return Result.error("金币不足~");
        }

        LambdaQueryWrapper<SignInRecord> freeQueryWrapper = new LambdaQueryWrapper<>();
        freeQueryWrapper.eq(SignInRecord::getUserId, userId);
        freeQueryWrapper.eq(SignInRecord::getSignDate, today);
        freeQueryWrapper.eq(SignInRecord::getType, "wheel_free");
        long freeSpins = signInRecordMapper.selectCount(freeQueryWrapper);

        LambdaQueryWrapper<SignInRecord> coinQueryWrapper = new LambdaQueryWrapper<>();
        coinQueryWrapper.eq(SignInRecord::getUserId, userId);
        coinQueryWrapper.eq(SignInRecord::getSignDate, today);
        coinQueryWrapper.eq(SignInRecord::getType, "wheel_coin");
        long coinSpins = signInRecordMapper.selectCount(coinQueryWrapper);

        if (coinSpins >= MAX_COIN_SPINS) {
            return Result.error("今日金币抽奖次数已用完~");
        }

        coinService.addCoinRecord(userId, -COIN_SPIN_COST, "EXPENSE", "幸运转盘-金币抽奖");

        int prizeIndex = getRandomPrizeIndex();
        Map<String, Object> prize = getPrizeByIndex(prizeIndex);

        SignInRecord record = new SignInRecord();
        record.setUserId(userId);
        record.setSignDate(today);
        record.setCoinsEarned((Integer) prize.get("coins"));
        record.setType("wheel_coin");
        signInRecordMapper.insert(record);

        if ((Integer) prize.get("coins") > 0) {
            coinService.addCoinRecord(userId, (Integer) prize.get("coins"), "INCOME", "幸运转盘-" + prize.get("name"));
        }

        Map<String, Object> result = new HashMap<>();
        result.put("prizeIndex", prizeIndex);
        result.put("prize", prize);
        result.put("freeSpinsLeft", MAX_FREE_SPINS - freeSpins);
        result.put("coinSpinsLeft", MAX_COIN_SPINS - coinSpins - 1);

        user = userService.getById(userId);
        result.put("userCoins", user != null && user.getCoins() != null ? user.getCoins() : 0);

        return Result.success(result);
    }

    private int getRandomPrizeIndex() {
        int[] weights = {1, 5, 20, 10, 15, 19, 30};
        int totalWeight = 0;
        for (int w : weights) totalWeight += w;
        
        double random = Math.random() * totalWeight;
        
        for (int i = 0; i < weights.length; i++) {
            random -= weights[i];
            if (random <= 0) {
                return i;
            }
        }
        return weights.length - 1;
    }

    private Map<String, Object> getPrizeByIndex(int index) {
        Object[][] prizes = {
            {"🎀", "超级大奖", "500金币 + 专属头像框7天", 500},
            {"🎮", "游戏礼包", "200金币 + 游戏加成卡", 200},
            {"💰", "金币奖励", "获得88金币", 88},
            {"📝", "动态置顶", "动态置顶24小时", 0},
            {"🎨", "专属表情包", "解锁1个专属表情包", 0},
            {"🌟", "经验加成", "经验值+50", 0},
            {"🐱", "谢谢参与", "安慰奖：10金币", 10}
        };
        
        Map<String, Object> result = new HashMap<>();
        result.put("icon", prizes[index][0]);
        result.put("name", prizes[index][1]);
        result.put("desc", prizes[index][2]);
        result.put("coins", prizes[index][3]);
        return result;
    }
}
