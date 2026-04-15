package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.*;
import com.ice.cute_game.mapper.PostMapper;
import com.ice.cute_game.mapper.RelationMapper;
import com.ice.cute_game.mapper.UserPrivacyMapper;
import com.ice.cute_game.service.UserPrivacyService;
import com.ice.cute_game.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class UserPrivacyServiceImpl extends ServiceImpl<UserPrivacyMapper, UserPrivacy> implements UserPrivacyService {

    @Autowired
    private UserService userService;

    @Autowired
    private RelationMapper relationMapper;

    @Autowired
    private PostMapper postMapper;

    /**
     * 获取用户的隐私设置记录，不存在则自动初始化默认值
     */
    private UserPrivacy getOrCreate(Long userId) {
        UserPrivacy privacy = this.lambdaQuery().eq(UserPrivacy::getUserId, userId).one();
        if (privacy == null) {
            privacy = new UserPrivacy();
            privacy.setUserId(userId);
            // 默认全部公开，邮箱和手机默认私密
            privacy.setShowBirthday(1);
            privacy.setShowEmail(0);

            privacy.setShowRegion(1);
            privacy.setShowJob(1);
            privacy.setShowSignature(1);
            privacy.setShowGameScore(1);
            privacy.setShowPosts(1);
            privacy.setShowAchievements(1);
            privacy.setShowBoard(1);
            privacy.setCreatedAt(LocalDateTime.now());
            privacy.setUpdatedAt(LocalDateTime.now());
            this.save(privacy);
        }
        return privacy;
    }

    @Override
    public Result<UserPublicProfileVO> getPublicProfile(Long userId) {
        // 1. 查询用户基本信息
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("该用户不存在");
        }

        // 2. 查询隐私设置
        UserPrivacy privacy = getOrCreate(userId);

        // 3. 组装公开资料 VO
        UserPublicProfileVO vo = new UserPublicProfileVO();
        // 始终公开的字段
        vo.setId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setUsername(user.getUsername());
        vo.setAvatar(user.getAvatar());
        vo.setGender(user.getGender());
        vo.setCreatedAt(user.getCreatedAt());
        vo.setCoins(user.getCoins());
        vo.setSignInDays(user.getSignInDays());

        // 根据隐私设置决定是否返回
        if (privacy.getShowBirthday() == 1) vo.setBirthday(user.getBirthday());
        if (privacy.getShowEmail() == 1) vo.setEmail(user.getEmail());

        if (privacy.getShowRegion() == 1) vo.setRegion(user.getRegion());
        if (privacy.getShowJob() == 1) vo.setJob(user.getJob());
        if (privacy.getShowSignature() == 1) vo.setSignature(user.getSignature());

        // 统计数据（关注/粉丝/动态数）暂时设为 0，前端再异步加载
        vo.setFollowingCount(0);
        vo.setFollowerCount(0);
        vo.setPostCount(0);

        return Result.success(vo);
    }

    @Override
    public Result<UserPrivacy> getMyPrivacy(Long userId) {
        UserPrivacy privacy = getOrCreate(userId);
        return Result.success(privacy);
    }

    @Override
    public Result<Map<String, Integer>> getPublicPrivacy(Long userId) {
        UserPrivacy privacy = getOrCreate(userId);
        Map<String, Integer> publicFields = new HashMap<>();
        publicFields.put("showBirthday", privacy.getShowBirthday());
        publicFields.put("showEmail", privacy.getShowEmail());
        publicFields.put("showRegion", privacy.getShowRegion());
        publicFields.put("showJob", privacy.getShowJob());
        publicFields.put("showSignature", privacy.getShowSignature());
        publicFields.put("showGameScore", privacy.getShowGameScore());
        publicFields.put("showPosts", privacy.getShowPosts());
        publicFields.put("showAchievements", privacy.getShowAchievements());
        publicFields.put("showBoard", privacy.getShowBoard());
        return Result.success(publicFields);
    }

    @Override
    public Result<Map<String, Object>> getPublicStats(Long userId) {
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("该用户不存在");
        }

        UserPrivacy privacy = getOrCreate(userId);

        Map<String, Object> stats = new HashMap<>();
        stats.put("userId", userId);
        stats.put("nickname", user.getNickname());
        stats.put("avatar", user.getAvatar());

        Long followingCount = relationMapper.selectCount(
                new LambdaQueryWrapper<UserFollow>().eq(UserFollow::getFollowerId, userId));
        Long followerCount = relationMapper.selectCount(
                new LambdaQueryWrapper<UserFollow>().eq(UserFollow::getFollowingId, userId));
        stats.put("followingCount", followingCount);
        stats.put("followerCount", followerCount);

        if (privacy.getShowPosts() != null && privacy.getShowPosts() == 1) {
            Long postCount = postMapper.selectCount(
                    new LambdaQueryWrapper<Post>().eq(Post::getUserId, userId));
            stats.put("postCount", postCount);
        } else {
            stats.put("postCount", 0);
        }

        return Result.success(stats);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> updatePrivacy(Long userId, PrivacyUpdateDTO dto) {
        UserPrivacy privacy = getOrCreate(userId);

        // 只更新传入的非 null 字段
        if (dto.getShowBirthday() != null) privacy.setShowBirthday(dto.getShowBirthday());
        if (dto.getShowEmail() != null) privacy.setShowEmail(dto.getShowEmail());

        if (dto.getShowRegion() != null) privacy.setShowRegion(dto.getShowRegion());
        if (dto.getShowJob() != null) privacy.setShowJob(dto.getShowJob());
        if (dto.getShowSignature() != null) privacy.setShowSignature(dto.getShowSignature());
        if (dto.getShowGameScore() != null) privacy.setShowGameScore(dto.getShowGameScore());
        if (dto.getShowPosts() != null) privacy.setShowPosts(dto.getShowPosts());
        if (dto.getShowAchievements() != null) privacy.setShowAchievements(dto.getShowAchievements());
        if (dto.getShowBoard() != null) privacy.setShowBoard(dto.getShowBoard());

        privacy.setUpdatedAt(LocalDateTime.now());
        this.updateById(privacy);
        return Result.success("隐私设置已更新");
    }

    @Override
    public boolean isFieldVisible(Long userId, String fieldName) {
        UserPrivacy privacy = getOrCreate(userId);
        Integer value = switch (fieldName) {
            case "showBirthday" -> privacy.getShowBirthday();
            case "showEmail" -> privacy.getShowEmail();
            case "showRegion" -> privacy.getShowRegion();
            case "showJob" -> privacy.getShowJob();
            case "showSignature" -> privacy.getShowSignature();
            case "showGameScore" -> privacy.getShowGameScore();
            case "showPosts" -> privacy.getShowPosts();
            case "showAchievements" -> privacy.getShowAchievements();
            case "showBoard" -> privacy.getShowBoard();
            default -> 1;
        };
        return value != null && value == 1;
    }
}
