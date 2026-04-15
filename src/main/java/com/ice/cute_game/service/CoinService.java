package com.ice.cute_game.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ice.cute_game.entity.CoinRecord;
import com.ice.cute_game.entity.Result;

import java.util.List;

public interface CoinService extends IService<CoinRecord> {
    Result<List<CoinRecord>> getCoinRecords(Long userId);
    Result<?> addCoinRecord(Long userId, Integer amount, String type, String description);
}
