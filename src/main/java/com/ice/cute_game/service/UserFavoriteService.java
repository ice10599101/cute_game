package com.ice.cute_game.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ice.cute_game.entity.FavoriteVO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.UserFavorite;
import java.util.List;

public interface UserFavoriteService extends IService<UserFavorite> {
    Result<?> toggleFavorite(Long userId, Long targetId, String type);
    Result<List<FavoriteVO>> getMyFavorites(Long userId, String type);
}