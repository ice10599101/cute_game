package com.ice.cute_game.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ice.cute_game.entity.Blog;
import com.ice.cute_game.entity.Competition;
import com.ice.cute_game.entity.Game;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;

import java.util.Map;

public interface AdminService {

    Result<Map<String, Object>> getDashboardStats();

    Result<Page<User>> getUserPage(int current, int size);

    Result<?> toggleUserStatus(Long targetUserId);

    Result<?> updateUser(User user);

    Result<?> deletePostForce(Long postId);

    Result<Page<Blog>> getBlogPage(int current, int size, Integer status, String keyword);

    Result<?> toggleBlogStatus(Long blogId, Integer status);

    Result<?> deleteBlogForce(Long blogId);

    Result<?> publishGame(Game game);

    Result<?> updateGame(Game game);

    Result<?> deleteGame(Long gameId);

    Result<?> publishCompetition(Competition competition);

    Result<?> updateCompetition(Competition competition);

    Result<?> deleteCompetition(Long competitionId);
}