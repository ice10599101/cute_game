package com.ice.cute_game.controller;

import com.ice.cute_game.entity.CommentVO;
import com.ice.cute_game.entity.PageVO;
import com.ice.cute_game.entity.Post;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.CommentService;
import com.ice.cute_game.service.PostService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/post")
@Tag(name = "动态社区", description = "提供日志发布、点赞、评论及动态墙功能")
public class PostController {

    @Autowired
    private PostService postService;

    @Autowired
    private CommentService commentService;

    @Operation(summary = "发布动态", description = "需要登录，images字段传图片路径")
    @PostMapping("/create")
    public Result<?> create(@RequestBody Post post, HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return postService.createPost(post, userId);
    }

    @Operation(summary = "删除动态", description = "只能删除自己发布的动态")
    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id, HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return postService.deletePost(id, userId);
    }

    @Operation(summary = "更新动态", description = "只能更新自己发布的动态")
    @PostMapping("/update/{id}")
    public Result<?> update(@PathVariable Long id, @RequestBody Map<String, String> requestBody, HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        String content = requestBody.get("content");
        return postService.updatePost(id, content, userId);
    }

    @Operation(summary = "给动态点赞/取消点赞", description = "基于Redis Set实现，重复调用即取消")
    @PostMapping("/like")
    public Result<Integer> likePost(@RequestParam Long postId, HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return postService.likePost(postId, userId);
    }

    @Operation(summary = "发表评论")
    @PostMapping("/comment/add")
    public Result<?> addComment(@RequestParam Long postId, @RequestParam String content, HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return commentService.addComment(postId, content, userId);
    }

    @Operation(summary = "全服动态墙", description = "公开接口。支持分页，默认每页10条")
    @GetMapping("/all-list")
    public Result<PageVO<Map<String, Object>>> getAllPosts(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size,
            HttpServletRequest request) {
        Long currentUserId = UserContext.getCurrentUserId(request);
        return postService.getAllPosts(currentUserId, page, size);
    }

    @Operation(summary = "获取指定用户的动态列表", description = "传userId查他人，不传查自己")
    @GetMapping("/my-list")
    public Result<List<Post>> getMyPosts(
            @RequestParam(required = false) Long userId,
            HttpServletRequest request) {
        if (userId == null) {
            Long currentUserId = UserContext.getCurrentUserId(request);
            if (currentUserId == null) return Result.error("请先登录！");
            userId = currentUserId;
        }
        return postService.getMyPosts(userId);
    }

    @Operation(summary = "查看某动态的所有评论", description = "公开接口，包含评论者头像昵称")
    @GetMapping("/comments")
    public Result<List<CommentVO>> getComments(@RequestParam Long postId) {
        return commentService.getCommentsByPostId(postId);
    }

    @Operation(summary = "上传动态图片", description = "需要登录，支持 JPG、PNG、GIF、WEBP 格式")
    @PostMapping("/upload-image")
    public Result<String> uploadImage(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");
        return postService.uploadPostImage(userId, file);
    }
}