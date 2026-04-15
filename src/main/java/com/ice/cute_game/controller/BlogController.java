package com.ice.cute_game.controller;

import com.ice.cute_game.entity.Blog;
import com.ice.cute_game.entity.BlogVO;
import com.ice.cute_game.entity.PageVO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.BlogService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/blog")
@Tag(name = "博客系统", description = "博客发布、浏览、互动")
public class BlogController {

    @Autowired
    private BlogService blogService;

    @Autowired
    private com.ice.cute_game.service.BlogCommentService blogCommentService;

    @Autowired
    private com.ice.cute_game.service.UserService userService;

    private Long getCurrentUserId(HttpServletRequest request) {
        return UserContext.getCurrentUserId(request);
    }

    private String getClientId(HttpServletRequest request, Long userId) {
        if (userId != null) return "u" + userId;
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty()) ip = request.getHeader("X-Real-IP");
        if (ip == null || ip.isEmpty()) ip = request.getRemoteAddr();
        return "ip" + ip;
    }

    @Operation(summary = "发布博客")
    @PostMapping("/create")
    public Result<BlogVO> createBlog(@RequestBody Blog blog, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return blogService.createBlog(blog, userId);
    }

    @Operation(summary = "更新博客")
    @PutMapping("/update/{id}")
    public Result<BlogVO> updateBlog(@PathVariable Long id, @RequestBody Blog blog, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return blogService.updateBlog(id, blog, userId);
    }

    @Operation(summary = "删除博客")
    @DeleteMapping("/{id}")
    public Result<?> deleteBlog(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return blogService.deleteBlog(id, userId);
    }

    @Operation(summary = "获取博客详情")
    @GetMapping("/detail/{id}")
    public Result<BlogVO> getBlogDetail(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        String clientId = getClientId(request, userId);
        return blogService.getBlogDetail(id, userId, clientId);
    }

    @Operation(summary = "获取博客列表")
    @GetMapping("/list")
    public Result<PageVO<BlogVO>> getBlogList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        return blogService.getBlogList(userId, page, size, category, keyword);
    }

    @Operation(summary = "获取我的博客")
    @GetMapping("/my-list")
    public Result<PageVO<BlogVO>> getMyBlogs(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return blogService.getMyBlogs(userId, page, size, status);
    }

    @Operation(summary = "获取用户公开博客")
    @GetMapping("/user-list")
    public Result<PageVO<BlogVO>> getUserBlogs(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return blogService.getUserBlogs(userId, page, size);
    }

    @Operation(summary = "点赞/取消点赞")
    @PostMapping("/like")
    public Result<Integer> likeBlog(@RequestParam Long blogId, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return blogService.likeBlog(blogId, userId);
    }

    @Operation(summary = "分享博客")
    @PostMapping("/share")
    public Result<Integer> shareBlog(@RequestParam Long blogId, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        String clientId = getClientId(request, userId);
        return blogService.shareBlog(blogId, clientId);
    }

    @Operation(summary = "收藏博客")
    @PostMapping("/bookmark")
    public Result<?> bookmarkBlog(@RequestParam Long blogId, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return blogService.bookmarkBlog(blogId, userId);
    }

    @Operation(summary = "取消收藏")
    @PostMapping("/bookmark/remove")
    public Result<?> removeBookmark(@RequestParam Long blogId, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return blogService.removeBookmark(blogId, userId);
    }

    @Operation(summary = "获取收藏列表")
    @GetMapping("/bookmarks")
    public Result<PageVO<BlogVO>> getBookmarkedBlogs(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return blogService.getBookmarkedBlogs(userId, page, size);
    }

    @Operation(summary = "热门博客")
    @GetMapping("/hot")
    public Result<List<BlogVO>> getHotBlogs(@RequestParam(defaultValue = "10") Integer limit) {
        return blogService.getHotBlogs(limit);
    }

    @Operation(summary = "获取所有标签")
    @GetMapping("/tags")
    public Result<List<String>> getAllTags() {
        return blogService.getAllTags();
    }

    @Operation(summary = "按标签筛选博客")
    @GetMapping("/tag/{tag}")
    public Result<PageVO<BlogVO>> getBlogsByTag(
            @PathVariable String tag,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        return blogService.getBlogsByTag(userId, tag, page, size);
    }

    @Operation(summary = "置顶/取消置顶(管理员)")
    @PostMapping("/toggle-top")
    public Result<?> toggleTop(@RequestParam Long blogId, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        com.ice.cute_game.entity.User user = userService.getById(userId);
        if (user == null || user.getRole() != 1) return Result.error("无权操作，仅管理员可置顶");
        return blogService.toggleTop(blogId);
    }

    @Operation(summary = "相关博客推荐")
    @GetMapping("/related/{id}")
    public Result<List<BlogVO>> getRelatedBlogs(
            @PathVariable Long id,
            @RequestParam(defaultValue = "5") Integer limit) {
        return blogService.getRelatedBlogs(id, limit);
    }

    @Operation(summary = "举报博客")
    @PostMapping("/report")
    public Result<?> reportBlog(@RequestParam Long blogId, @RequestParam String reason, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return blogService.reportBlog(blogId, userId, reason);
    }

    @Operation(summary = "上传博客图片")
    @PostMapping(value = "/upload-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<String> uploadBlogImage(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return blogService.uploadBlogImage(userId, file);
    }

    @Operation(summary = "评论博客")
    @PostMapping("/comment/add")
    public Result<?> addComment(@RequestBody Map<String, Object> requestBody, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        Long blogId = Long.valueOf(requestBody.get("blogId").toString());
        String content = (String) requestBody.get("content");
        Long parentId = requestBody.get("parentId") != null ? Long.valueOf(requestBody.get("parentId").toString()) : null;
        Long replyToUserId = requestBody.get("replyToUserId") != null ? Long.valueOf(requestBody.get("replyToUserId").toString()) : null;
        return blogCommentService.addComment(blogId, content, parentId, replyToUserId, userId);
    }

    @Operation(summary = "获取评论列表(分页)")
    @GetMapping("/comments")
    public Result<?> getComments(
            @RequestParam Long blogId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        return blogCommentService.getCommentsByBlogId(blogId, userId, page, size);
    }

    @Operation(summary = "点赞/取消点赞评论")
    @PostMapping("/comment/like")
    public Result<Integer> likeComment(@RequestParam Long commentId, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return blogCommentService.likeComment(commentId, userId);
    }

    @Operation(summary = "删除评论")
    @DeleteMapping("/comment/{id}")
    public Result<?> deleteComment(@PathVariable Long id, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录");
        return blogCommentService.deleteComment(id, userId);
    }

    @Operation(summary = "RSS订阅")
    @GetMapping(value = "/rss", produces = "application/xml;charset=UTF-8")
    public ResponseEntity<byte[]> getRssFeed() {
        Result<List<BlogVO>> result = blogService.getHotBlogs(20);
        List<BlogVO> blogs = result.getData();

        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<rss version=\"2.0\">\n");
        sb.append("  <channel>\n");
        sb.append("    <title>萌友游戏 - 博客</title>\n");
        sb.append("    <link>https://cute-game.com/blog</link>\n");
        sb.append("    <description>萌友游戏社区最新博客文章</description>\n");
        sb.append("    <language>zh-CN</language>\n");

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss +0800");
        for (BlogVO blog : blogs) {
            sb.append("    <item>\n");
            sb.append("      <title><![CDATA[").append(blog.getTitle()).append("]]></title>\n");
            sb.append("      <link>https://cute-game.com/blog/").append(blog.getId()).append("</link>\n");
            sb.append("      <description><![CDATA[").append(blog.getSummary() != null ? blog.getSummary() : "").append("]]></description>\n");
            sb.append("      <author>").append(blog.getAuthorName() != null ? blog.getAuthorName() : "萌友").append("</author>\n");
            if (blog.getCreatedAt() != null) {
                sb.append("      <pubDate>").append(blog.getCreatedAt().format(fmt)).append("</pubDate>\n");
            }
            sb.append("    </item>\n");
        }

        sb.append("  </channel>\n");
        sb.append("</rss>");

        return ResponseEntity.ok()
                .contentType(new org.springframework.http.MediaType("application", "xml", StandardCharsets.UTF_8))
                .body(sb.toString().getBytes(StandardCharsets.UTF_8));
    }
}
