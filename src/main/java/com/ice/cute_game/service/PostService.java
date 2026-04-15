package com.ice.cute_game.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ice.cute_game.entity.PageVO;
import com.ice.cute_game.entity.Post;
import com.ice.cute_game.entity.Result;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

public interface PostService extends IService<Post> {

    Result<?> createPost(Post post, Long userId);

    Result<?> updatePost(Long postId, String content, Long userId);

    Result<?> deletePost(Long postId, Long userId);

    Result<Integer> likePost(Long postId, Long userId);

    Result<PageVO<Map<String, Object>>> getAllPosts(Long currentUserId, Integer page, Integer size);

    Result<List<Post>> getMyPosts(Long userId);

    Result<String> uploadPostImage(Long userId, MultipartFile file);
}