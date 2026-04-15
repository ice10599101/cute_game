package com.ice.cute_game.service;

import com.ice.cute_game.entity.*;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.web.multipart.MultipartFile;

public interface BlogService extends IService<Blog> {
    Result<BlogVO> createBlog(Blog blog, Long userId);
    Result<BlogVO> updateBlog(Long blogId, Blog blog, Long userId);
    Result<?> deleteBlog(Long blogId, Long userId);
    Result<BlogVO> getBlogDetail(Long blogId, Long currentUserId, String clientId);
    Result<PageVO<BlogVO>> getBlogList(Long currentUserId, Integer page, Integer size, String category, String keyword);
    Result<PageVO<BlogVO>> getMyBlogs(Long userId, Integer page, Integer size, Integer status);
    Result<PageVO<BlogVO>> getUserBlogs(Long userId, Integer page, Integer size);
    Result<Integer> likeBlog(Long blogId, Long userId);
    Result<Integer> shareBlog(Long blogId, String clientId);
    Result<String> uploadBlogImage(Long userId, MultipartFile file);

    Result<?> bookmarkBlog(Long blogId, Long userId);
    Result<?> removeBookmark(Long blogId, Long userId);
    Result<PageVO<BlogVO>> getBookmarkedBlogs(Long userId, Integer page, Integer size);
    Result<java.util.List<BlogVO>> getHotBlogs(Integer limit);
    Result<java.util.List<String>> getAllTags();
    Result<PageVO<BlogVO>> getBlogsByTag(Long currentUserId, String tag, Integer page, Integer size);
    Result<?> toggleTop(Long blogId);
    Result<java.util.List<BlogVO>> getRelatedBlogs(Long blogId, Integer limit);
    Result<?> reportBlog(Long blogId, Long userId, String reason);
    Result<java.util.List<BlogVO>> getBlogsByCategory(Long currentUserId, String category, Integer limit);
}
