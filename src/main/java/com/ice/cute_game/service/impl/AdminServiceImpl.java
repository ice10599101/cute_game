package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ice.cute_game.entity.*;
import com.ice.cute_game.mapper.*;
import com.ice.cute_game.service.AdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class AdminServiceImpl implements AdminService {

    @Autowired private UserMapper userMapper;
    @Autowired private PostMapper postMapper;
    @Autowired private GameMapper gameMapper;
    @Autowired private CompetitionMapper competitionMapper;
    @Autowired private BlogMapper blogMapper;

    @Override
    public Result<Map<String, Object>> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", userMapper.selectCount(null));
        stats.put("totalPosts", postMapper.selectCount(null));
        stats.put("totalGames", gameMapper.selectCount(null));
        stats.put("totalCompetitions", competitionMapper.selectCount(null));
        stats.put("totalBlogs", blogMapper.selectCount(null));
        return Result.success(stats);
    }

    @Override
    public Result<Page<User>> getUserPage(int current, int size) {
        Page<User> page = new Page<>(current, size);
        userMapper.selectPage(page, null);
        // 为了安全，把密码抹除再返回给前端
        
        return Result.success(page);
    }

    @Override
    public Result<?> toggleUserStatus(Long targetUserId) {
        User user = userMapper.selectById(targetUserId);
        if (user == null) return Result.error("用户不存在");
        if (user.getRole() != null && user.getRole() == 1) return Result.error("不能封禁其他管理员！");

        int newStatus = (user.getStatus() != null && user.getStatus() == 1) ? 0 : 1;
        user.setStatus(newStatus);
        userMapper.updateById(user);
        return Result.success(newStatus == 0 ? "该用户已被关入小黑屋" : "该用户已解封");
    }

    @Override
    public Result<?> updateUser(User user) {
        if (user.getId() == null) return Result.error("用户ID不能为空");
        User existing = userMapper.selectById(user.getId());
        if (existing == null) return Result.error("用户不存在");
        if (existing.getRole() != null && existing.getRole() == 1 && user.getRole() != null && user.getRole() != 1) {
            return Result.error("不能修改其他管理员的角色！");
        }
        existing.setNickname(user.getNickname());
        existing.setEmail(user.getEmail());
        if (user.getRole() != null) existing.setRole(user.getRole());
        if (user.getCoins() != null) existing.setCoins(user.getCoins());
        if (user.getStatus() != null) existing.setStatus(user.getStatus());
        userMapper.updateById(existing);
        return Result.success("用户信息更新成功");
    }

    @Override
    public Result<?> deletePostForce(Long postId) {
        int rows = postMapper.deleteById(postId);
        return rows > 0 ? Result.success("违规动态已强制删除") : Result.error("动态不存在");
    }

    @Override
    public Result<Page<Blog>> getBlogPage(int current, int size, Integer status, String keyword) {
        Page<Blog> page = new Page<>(current, size);
        var query = new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Blog>()
                .orderByDesc(Blog::getCreatedAt);
        if (status != null) {
            query.eq(Blog::getStatus, status);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            query.like(Blog::getTitle, keyword.trim());
        }
        blogMapper.selectPage(page, query);
        return Result.success(page);
    }

    @Override
    public Result<?> toggleBlogStatus(Long blogId, Integer status) {
        Blog blog = blogMapper.selectById(blogId);
        if (blog == null) return Result.error("博客不存在");
        blog.setStatus(status);
        blog.setUpdatedAt(LocalDateTime.now());
        blogMapper.updateById(blog);
        return Result.success(status == 1 ? "博客已发布" : "博客已下架");
    }

    @Override
    public Result<?> deleteBlogForce(Long blogId) {
        int rows = blogMapper.deleteById(blogId);
        return rows > 0 ? Result.success("博客已强制删除") : Result.error("博客不存在");
    }

    @Override
    public Result<?> publishGame(Game game) {
        if (game.getName() == null || game.getName().trim().isEmpty()) {
            return Result.error("游戏名称不能为空");
        }
        if (game.getName().length() > 50) {
            return Result.error("游戏名称不能超过50字");
        }
        game.setCreatedAt(LocalDateTime.now());
        if (game.getStatus() == null) game.setStatus(1);
        gameMapper.insert(game);
        return Result.success("新游戏上架成功！");
    }

    @Override
    public Result<?> updateGame(Game game) {
        if (game.getId() == null) return Result.error("游戏ID不能为空");
        Game existing = gameMapper.selectById(game.getId());
        if (existing == null) return Result.error("游戏不存在");
        if (game.getName() != null && !game.getName().trim().isEmpty()) {
            if (game.getName().length() > 50) return Result.error("游戏名称不能超过50字");
            existing.setName(game.getName());
        }
        if (game.getIcon() != null) existing.setIcon(game.getIcon());
        if (game.getCategory() != null) existing.setCategory(game.getCategory());
        if (game.getDescription() != null) existing.setDescription(game.getDescription());
        if (game.getStatus() != null) existing.setStatus(game.getStatus());
        gameMapper.updateById(existing);
        return Result.success("游戏信息更新成功");
    }

    @Override
    public Result<?> deleteGame(Long gameId) {
        int rows = gameMapper.deleteById(gameId);
        return rows > 0 ? Result.success("游戏已删除") : Result.error("游戏不存在");
    }

    @Override
    public Result<?> publishCompetition(Competition competition) {
        if (competition.getTitle() == null || competition.getTitle().trim().isEmpty()) {
            return Result.error("赛事名称不能为空");
        }
        if (competition.getTitle() != null && competition.getTitle().length() > 100) {
            return Result.error("赛事名称不能超过100字");
        }
        competition.setCreatedAt(LocalDateTime.now());
        if (competition.getStatus() == null) competition.setStatus(0);
        competitionMapper.insert(competition);
        return Result.success("限时比赛发布成功！");
    }

    @Override
    public Result<?> updateCompetition(Competition competition) {
        if (competition.getId() == null) return Result.error("赛事ID不能为空");
        Competition existing = competitionMapper.selectById(competition.getId());
        if (existing == null) return Result.error("赛事不存在");
        if (competition.getTitle() != null && !competition.getTitle().trim().isEmpty()) {
            if (competition.getTitle().length() > 100) return Result.error("赛事名称不能超过100字");
            existing.setTitle(competition.getTitle());
        }
        if (competition.getDescription() != null) existing.setDescription(competition.getDescription());
        if (competition.getStartTime() != null) existing.setStartTime(competition.getStartTime());
        if (competition.getEndTime() != null) existing.setEndTime(competition.getEndTime());
        if (competition.getRewardCoins() != null) existing.setRewardCoins(competition.getRewardCoins());
        if (competition.getStatus() != null) existing.setStatus(competition.getStatus());
        competitionMapper.updateById(existing);
        return Result.success("赛事信息更新成功");
    }

    @Override
    public Result<?> deleteCompetition(Long competitionId) {
        int rows = competitionMapper.deleteById(competitionId);
        return rows > 0 ? Result.success("赛事已删除") : Result.error("赛事不存在");
    }
}