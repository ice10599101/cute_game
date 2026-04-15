package com.ice.cute_game.controller;

import com.ice.cute_game.entity.PublicBoardVO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.ProfileBoardService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/board")
@Tag(name = "主页留言板", description = "个人主页的踩一踩、留言功能及全站布告墙")
public class ProfileBoardController {

    @Autowired
    private ProfileBoardService boardService;

    // ==================== 🌟首页公开接口 ====================

    @Operation(summary = "首页全站布告", description = "公开接口，获取最新的几条公开留言用于首页展示")
    @GetMapping("/public")
    public Result<List<PublicBoardVO>> getPublicBoard() {
        return Result.success(boardService.getLatestPublicMessages(5));
    }



    @Operation(summary = "发表留言")
    @PostMapping("/leave")
    public Result<?> leaveMessage(@RequestParam Long ownerId, @RequestParam String content, HttpServletRequest request) {
        Long currentUserId = UserContext.getCurrentUserId(request);
        if (currentUserId == null) return Result.error("请先登录！");
        return boardService.leaveMessage(ownerId, currentUserId, content);
    }

    @Operation(summary = "查看某人的留言板", description = "公开接口，任何人可看")
    @GetMapping("/list")
    public Result<List<Map<String, Object>>> getBoardMessages(@RequestParam Long ownerId) {
        return boardService.getBoardMessages(ownerId);
    }

    @Operation(summary = "删除留言", description = "只有主页主人或留言发布者可删除")
    @DeleteMapping("/{id}")
    public Result<?> deleteMessage(@PathVariable Long id, HttpServletRequest request) {
        Long currentUserId = UserContext.getCurrentUserId(request);
        if (currentUserId == null) return Result.error("请先登录！");
        return boardService.deleteMessage(id, currentUserId);
    }
}