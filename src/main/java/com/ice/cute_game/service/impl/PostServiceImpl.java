package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.PageVO;
import com.ice.cute_game.entity.Post;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.mapper.PostMapper;
import com.ice.cute_game.service.FileUploadService;
import com.ice.cute_game.service.PostService;
import com.ice.cute_game.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PostServiceImpl extends ServiceImpl<PostMapper, Post> implements PostService {

    @Autowired
    private UserService userService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private com.ice.cute_game.service.UserStatisticsService userStatisticsService;

    @Autowired
    private com.ice.cute_game.service.MentionService mentionService;

    @Autowired
    private FileUploadService fileUploadService;

    @Override
    public Result<?> createPost(Post post, Long userId) {
        post.setUserId(userId);
        post.setCreatedAt(LocalDateTime.now());
        post.setUpdatedAt(LocalDateTime.now());
        post.setLikeCount(0);
        this.save(post);
        userStatisticsService.incrementPosts(userId);
        
        if (post.getContent() != null && post.getContent().contains("@")) {
            mentionService.parseAndCreateMentions(userId, post.getId(), null, post.getContent(), "post");
        }
        
        return Result.success("动态已发布！");
    }

    @Override
    public Result<?> updatePost(Long postId, String content, Long userId) {
        Post post = this.getById(postId);
        if (post == null) {
            return Result.error("动态不存在");
        }
        if (!post.getUserId().equals(userId)) {
            return Result.error("无权编辑此动态");
        }
        post.setContent(content);
        post.setUpdatedAt(LocalDateTime.now());
        this.updateById(post);
        return Result.success("动态已更新！");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> deletePost(Long postId, Long userId) {
        Post post = this.getById(postId);
        if (post != null && post.getUserId().equals(userId)) {
            this.removeById(postId);
            redisTemplate.delete("post:like:" + postId);
            return Result.success("动态已删除");
        }
        return Result.error("无权删除或动态不存在");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Integer> likePost(Long postId, Long userId) {
        String key = "post:like:" + postId;
        Boolean isMember = redisTemplate.opsForSet().isMember(key, userId.toString());

        if (Boolean.FALSE.equals(isMember)) {
            redisTemplate.opsForSet().add(key, userId.toString());
            this.lambdaUpdate()
                    .setSql("like_count = like_count + 1")
                    .eq(Post::getId, postId).update();
            userStatisticsService.incrementCommentsLikes(userId, postId, "post");
        } else {
            redisTemplate.opsForSet().remove(key, userId.toString());
            this.lambdaUpdate()
                    .setSql("like_count = like_count - 1")
                    .eq(Post::getId, postId).update();
        }

        Long size = redisTemplate.opsForSet().size(key);
        return Result.success(size != null ? size.intValue() : 0);
    }

    @Override
    public Result<PageVO<Map<String, Object>>> getAllPosts(Long currentUserId, Integer page, Integer size) {
        try {
            if (page == null || page < 1) page = 1;
            if (size == null || size < 1) size = 10;
            if (size > 50) size = 50;

            Page<Post> postPage = this.lambdaQuery()
                    .orderByDesc(Post::getCreatedAt)
                    .page(new Page<>(page, size));

            Set<Long> userIds = postPage.getRecords().stream()
                    .map(Post::getUserId)
                    .filter(id -> id != null)
                    .collect(Collectors.toSet());
            Map<Long, User> userMap = userIds.isEmpty() ? Map.of() :
                    userService.listByIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));

            List<Map<String, Object>> resultList = new ArrayList<>();
            for (Post post : postPage.getRecords()) {
                try {
                    Map<String, Object> item = new HashMap<>();
                    item.put("post", post);

                    if (post.getUserId() != null) {
                        User author = userMap.get(post.getUserId());
                        if (author != null) {
                            item.put("authorName", author.getNickname() != null ? author.getNickname() : "萌友");
                            item.put("authorAvatar", author.getAvatar());
                        }
                    }

                    boolean hasLiked = false;
                    if (currentUserId != null) {
                        String redisKey = "post:like:" + post.getId();
                        hasLiked = Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(redisKey, currentUserId.toString()));
                    }
                    item.put("hasLiked", hasLiked);
                    resultList.add(item);
                } catch (Exception e) {
                    log.error("处理动态失败 (ID: {}): {}", post.getId(), e.getMessage());
                }
            }

            PageVO<Map<String, Object>> pageVO = new PageVO<>();
            pageVO.setRecords(resultList);
            pageVO.setTotal(postPage.getTotal());
            pageVO.setPages(postPage.getPages());
            pageVO.setCurrent(postPage.getCurrent());
            pageVO.setSize(postPage.getSize());
            pageVO.setHasNext(postPage.hasNext());
            pageVO.setHasPrevious(postPage.hasPrevious());

            return Result.success(pageVO);
        } catch (Exception e) {
            log.error("获取所有动态失败: {}", e.getMessage());
            return Result.error("获取动态列表失败: " + e.getMessage());
        }
    }

    @Override
    public Result<List<Post>> getMyPosts(Long userId) {
        List<Post> myPosts = this.lambdaQuery()
                .eq(Post::getUserId, userId)
                .orderByDesc(Post::getCreatedAt)
                .list();
        return Result.success(myPosts);
    }

    @Override
    public Result<String> uploadPostImage(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.error("请选择一张图片上传哦！");
        }
        try {
            String imageUrl = fileUploadService.uploadPostImage(file);
            return Result.success(imageUrl);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
