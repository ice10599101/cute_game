package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.FavoriteVO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.UserFavorite;
import com.ice.cute_game.mapper.UserFavoriteMapper;
import com.ice.cute_game.service.UserFavoriteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserFavoriteServiceImpl extends ServiceImpl<UserFavoriteMapper, UserFavorite> implements UserFavoriteService {

    @Autowired
    private UserFavoriteMapper userFavoriteMapper;

    @Override
    public Result<?> toggleFavorite(Long userId, Long targetId, String type) {
        UserFavorite existing = this.lambdaQuery()
                .eq(UserFavorite::getUserId, userId)
                .eq(UserFavorite::getTargetId, targetId)
                .eq(UserFavorite::getType, type)
                .one();

        if (existing != null) {
            this.removeById(existing.getId());
            return Result.success("已取消收藏");
        } else {
            UserFavorite fav = new UserFavorite();
            fav.setUserId(userId);
            fav.setTargetId(targetId);
            fav.setType(type);
            fav.setCreatedAt(LocalDateTime.now());
            this.save(fav);
            return Result.success("收藏成功！");
        }
    }

    @Override
    public Result<List<FavoriteVO>> getMyFavorites(Long userId, String type) {
        List<FavoriteVO> list;
        if (type != null && !type.isEmpty()) {
            list = userFavoriteMapper.findFavoritesByType(userId, type);
        } else {
            list = userFavoriteMapper.findFavoritesWithDetails(userId);
        }
        return Result.success(list);
    }
}