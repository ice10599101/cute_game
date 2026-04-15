package com.ice.cute_game.controller;

import com.ice.cute_game.annotation.RequireAdmin;
import com.ice.cute_game.entity.Announcement;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.mapper.AnnouncementMapper;
import com.ice.cute_game.mapper.UserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/announcement")
@Tag(name = "网站公告", description = "管理员发布公告，用户查看公告列表")
public class AnnouncementController {

    @Autowired
    private AnnouncementMapper announcementMapper;

    @Autowired
    private UserMapper userMapper;

    @Operation(summary = "获取公告列表（公开）", description = "所有用户可访问，置顶公告在前")
    @GetMapping("/list")
    public Result<List<Map<String, Object>>> getList() {
        List<Announcement> all = announcementMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Announcement>()
                        .orderByDesc(Announcement::getPinned)
                        .orderByDesc(Announcement::getCreatedAt)
        );

        List<Map<String, Object>> result = new ArrayList<>();
        for (Announcement a : all) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", a.getId());
            map.put("title", a.getTitle());
            map.put("content", a.getContent());
            map.put("type", a.getType());
            map.put("pinned", a.getPinned());
            map.put("createdAt", a.getCreatedAt());
            map.put("updatedAt", a.getUpdatedAt());

            User author = userMapper.selectById(a.getAuthorId());
            if (author != null) {
                map.put("authorName", author.getNickname());
                map.put("authorAvatar", author.getAvatar());
            }
            result.add(map);
        }
        return Result.success(result);
    }

    @Operation(summary = "获取单条公告详情（公开）")
    @GetMapping("/detail")
    public Result<Map<String, Object>> getDetail(@RequestParam Long id) {
        Announcement a = announcementMapper.selectById(id);
        if (a == null) return Result.error("公告不存在");

        Map<String, Object> map = new HashMap<>();
        map.put("id", a.getId());
        map.put("title", a.getTitle());
        map.put("content", a.getContent());
        map.put("type", a.getType());
        map.put("pinned", a.getPinned());
        map.put("createdAt", a.getCreatedAt());
        map.put("updatedAt", a.getUpdatedAt());

        User author = userMapper.selectById(a.getAuthorId());
        if (author != null) {
            map.put("authorName", author.getNickname());
            map.put("authorAvatar", author.getAvatar());
        }
        return Result.success(map);
    }

    @Operation(summary = "管理员发布公告")
    @PostMapping("/publish")
    @RequireAdmin
    public Result<?> publish(@RequestBody Announcement announcement, HttpServletRequest request) {
        if (announcement.getTitle() == null || announcement.getTitle().trim().isEmpty()) {
            return Result.error("标题不能为空");
        }
        if (announcement.getContent() == null || announcement.getContent().trim().isEmpty()) {
            return Result.error("内容不能为空");
        }
        if (announcement.getTitle().length() > 100) {
            return Result.error("标题不能超过100字");
        }

        Long userId = (Long) request.getAttribute("userId");
        announcement.setAuthorId(userId);
        announcement.setCreatedAt(LocalDateTime.now());
        announcement.setUpdatedAt(LocalDateTime.now());
        if (announcement.getPinned() == null) announcement.setPinned(0);
        if (announcement.getType() == null) announcement.setType("notice");

        announcementMapper.insert(announcement);
        return Result.success("公告发布成功");
    }

    @Operation(summary = "管理员更新公告")
    @PutMapping("/publish")
    @RequireAdmin
    public Result<?> update(@RequestBody Announcement announcement, HttpServletRequest request) {
        if (announcement.getId() == null) {
            return Result.error("公告ID不能为空");
        }
        Announcement existing = announcementMapper.selectById(announcement.getId());
        if (existing == null) {
            return Result.error("公告不存在");
        }
        if (announcement.getTitle() != null && !announcement.getTitle().trim().isEmpty()) {
            existing.setTitle(announcement.getTitle());
        }
        if (announcement.getContent() != null && !announcement.getContent().trim().isEmpty()) {
            existing.setContent(announcement.getContent());
        }
        if (announcement.getType() != null) {
            existing.setType(announcement.getType());
        }
        if (announcement.getPinned() != null) {
            existing.setPinned(announcement.getPinned());
        }
        existing.setUpdatedAt(LocalDateTime.now());
        announcementMapper.updateById(existing);
        return Result.success("公告更新成功");
    }

    @Operation(summary = "管理员删除公告")
    @DeleteMapping("/{id}")
    @RequireAdmin
    public Result<?> delete(@PathVariable Long id) {
        int rows = announcementMapper.deleteById(id);
        return rows > 0 ? Result.success("公告已删除") : Result.error("公告不存在");
    }

    @Operation(summary = "管理员置顶/取消置顶")
    @PostMapping("/toggle-pin")
    @RequireAdmin
    public Result<?> togglePin(@RequestParam Long id) {
        Announcement a = announcementMapper.selectById(id);
        if (a == null) return Result.error("公告不存在");
        int newPin = (a.getPinned() != null && a.getPinned() == 1) ? 0 : 1;
        a.setPinned(newPin);
        a.setUpdatedAt(LocalDateTime.now());
        announcementMapper.updateById(a);
        return Result.success(newPin == 1 ? "已置顶" : "已取消置顶");
    }
}
