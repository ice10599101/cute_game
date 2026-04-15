package com.ice.cute_game.controller;

import com.ice.cute_game.annotation.RequireAdmin;
import com.ice.cute_game.entity.CoinRecord;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.CoinService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/coin")
@Tag(name = "金币管理", description = "金币记录查询与管理")
public class CoinController {

    @Autowired
    private CoinService coinService;

    @Operation(summary = "获取用户金币记录")
    @GetMapping("/records")
    public Result<List<CoinRecord>> getCoinRecords(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return coinService.getCoinRecords(userId);
    }

    @Operation(summary = "增加金币（仅管理员）")
    @PostMapping("/add")
    @RequireAdmin
    public Result<?> addCoin(HttpServletRequest request,
                              @RequestParam Long targetUserId,
                              @RequestParam Integer amount,
                              @RequestParam String reason) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        if (targetUserId == null) return Result.error("请指定目标用户");
        if (amount <= 0) return Result.error("金额必须大于0！");
        if (reason == null || reason.trim().isEmpty()) return Result.error("原因不能为空！");
        if (reason.length() > 100) return Result.error("原因不能超过100字");
        return coinService.addCoinRecord(targetUserId, amount, "INCOME", "管理员操作: " + reason);
    }

    @Operation(summary = "扣除金币（仅管理员）")
    @PostMapping("/deduct")
    @RequireAdmin
    public Result<?> deductCoin(HttpServletRequest request,
                                 @RequestParam Long targetUserId,
                                 @RequestParam Integer amount,
                                 @RequestParam String reason) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        if (targetUserId == null) return Result.error("请指定目标用户");
        if (amount <= 0) return Result.error("金额必须大于0！");
        if (reason == null || reason.trim().isEmpty()) return Result.error("原因不能为空！");
        if (reason.length() > 100) return Result.error("原因不能超过100字");
        return coinService.addCoinRecord(targetUserId, -amount, "EXPENSE", "管理员操作: " + reason);
    }
}
