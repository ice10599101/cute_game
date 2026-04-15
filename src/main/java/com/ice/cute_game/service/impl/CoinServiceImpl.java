package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.CoinRecord;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.mapper.CoinRecordMapper;
import com.ice.cute_game.service.CoinService;
import com.ice.cute_game.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CoinServiceImpl extends ServiceImpl<CoinRecordMapper, CoinRecord> implements CoinService {

    @Autowired
    private UserService userService;

    @Override
    public Result<List<CoinRecord>> getCoinRecords(Long userId) {
        List<CoinRecord> records = this.list(
                new LambdaQueryWrapper<CoinRecord>()
                        .eq(CoinRecord::getUserId, userId)
                        .orderByDesc(CoinRecord::getCreatedAt)
        );
        return Result.success(records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> addCoinRecord(Long userId, Integer amount, String type, String description) {
        if (amount < 0) {
            int updated = userService.lambdaUpdate()
                    .setSql("coins = coins + " + amount)
                    .eq(User::getId, userId)
                    .gt(User::getCoins, -amount - 1)
                    .update() ? 1 : 0;
            if (updated == 0) {
                return Result.error("金币不足！");
            }
        } else {
            userService.lambdaUpdate()
                    .setSql("coins = coins + " + amount)
                    .eq(User::getId, userId)
                    .update();
        }

        CoinRecord record = new CoinRecord();
        record.setUserId(userId);
        record.setAmount(amount);
        record.setType(type);
        record.setDescription(description);
        record.setCreatedAt(LocalDateTime.now());
        this.save(record);

        return Result.success();
    }
}
