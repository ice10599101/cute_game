package com.ice.cute_game.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ice.cute_game.entity.*;
import com.ice.cute_game.mapper.BlogBookmarkMapper;
import com.ice.cute_game.mapper.BlogMapper;
import com.ice.cute_game.mapper.BlogReportMapper;
import com.ice.cute_game.service.BlogService;
import com.ice.cute_game.service.FileUploadService;
import com.ice.cute_game.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class BlogServiceImpl extends ServiceImpl<BlogMapper, Blog> implements BlogService {

    @Autowired
    private UserService userService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private FileUploadService fileUploadService;

    @Autowired
    private BlogBookmarkMapper bookmarkMapper;

    @Autowired
    private BlogReportMapper reportMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<BlogVO> createBlog(Blog blog, Long userId) {
        if (!StringUtils.hasText(blog.getTitle())) {
            return Result.error("博客标题不能为空");
        }
        if (!StringUtils.hasText(blog.getContent())) {
            return Result.error("博客内容不能为空");
        }

        blog.setUserId(userId);
        blog.setCreatedAt(LocalDateTime.now());
        blog.setUpdatedAt(LocalDateTime.now());
        blog.setViewCount(0);
        blog.setLikeCount(0);
        blog.setBookmarkCount(0);
        if (blog.getStatus() == null) {
            blog.setStatus(0);
        }
        if (blog.getIsTop() == null) {
            blog.setIsTop(false);
        }
        if (!StringUtils.hasText(blog.getSummary()) && blog.getContent().length() > 200) {
            blog.setSummary(blog.getContent().substring(0, 200) + "...");
        } else if (!StringUtils.hasText(blog.getSummary())) {
            blog.setSummary(blog.getContent());
        }

        this.save(blog);
        return Result.success(convertToVO(blog, userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<BlogVO> updateBlog(Long blogId, Blog blog, Long userId) {
        Blog existing = this.getById(blogId);
        if (existing == null) {
            return Result.error("博客不存在");
        }
        if (!existing.getUserId().equals(userId)) {
            return Result.error("无权编辑此博客");
        }

        if (StringUtils.hasText(blog.getTitle())) {
            existing.setTitle(blog.getTitle());
        }
        if (StringUtils.hasText(blog.getContent())) {
            existing.setContent(blog.getContent());
            if (!StringUtils.hasText(blog.getSummary())) {
                if (blog.getContent().length() > 200) {
                    existing.setSummary(blog.getContent().substring(0, 200) + "...");
                } else {
                    existing.setSummary(blog.getContent());
                }
            }
        }
        if (blog.getCoverImage() != null) {
            existing.setCoverImage(blog.getCoverImage());
        }
        if (StringUtils.hasText(blog.getSummary())) {
            existing.setSummary(blog.getSummary());
        }
        if (blog.getCategory() != null) {
            existing.setCategory(blog.getCategory());
        }
        if (blog.getTags() != null) {
            existing.setTags(blog.getTags());
        }
        if (blog.getStatus() != null) {
            existing.setStatus(blog.getStatus());
        }
        existing.setUpdatedAt(LocalDateTime.now());

        this.updateById(existing);
        return Result.success(convertToVO(existing, userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> deleteBlog(Long blogId, Long userId) {
        Blog blog = this.getById(blogId);
        if (blog == null) {
            return Result.error("博客不存在");
        }
        if (!blog.getUserId().equals(userId)) {
            return Result.error("无权删除此博客");
        }
        this.removeById(blogId);
        redisTemplate.delete("blog:like:" + blogId);

        if (blog.getCoverImage() != null && blog.getCoverImage().startsWith("http")) {
            fileUploadService.deleteFile(blog.getCoverImage());
        }

        LambdaQueryWrapper<BlogBookmark> bw = new LambdaQueryWrapper<>();
        bw.eq(BlogBookmark::getBlogId, blogId);
        bookmarkMapper.delete(bw);

        return Result.success("博客已删除");
    }

    @Override
    public Result<BlogVO> getBlogDetail(Long blogId, Long currentUserId, String clientId) {
        Blog blog = this.getById(blogId);
        if (blog == null) {
            return Result.error("博客不存在");
        }
        if (blog.getStatus() != 1) {
            if (currentUserId == null || !currentUserId.equals(blog.getUserId())) {
                return Result.error("博客不存在");
            }
        }

        String viewKey = "blog:view:" + blogId + ":" + (currentUserId != null ? "u" + currentUserId : "ip" + clientId);
        Boolean hasViewed = redisTemplate.opsForValue().setIfAbsent(viewKey, "1", java.time.Duration.ofHours(1));
        if (Boolean.TRUE.equals(hasViewed)) {
            this.lambdaUpdate()
                    .setSql("view_count = view_count + 1")
                    .eq(Blog::getId, blogId).update();
            blog.setViewCount(blog.getViewCount() + 1);
        }

        return Result.success(convertToVO(blog, currentUserId));
    }

    @Override
    public Result<PageVO<BlogVO>> getBlogList(Long currentUserId, Integer page, Integer size, String category, String keyword) {
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 10;
        if (size > 50) size = 50;

        var query = this.lambdaQuery()
                .eq(Blog::getStatus, 1)
                .orderByDesc(Blog::getIsTop)
                .orderByDesc(Blog::getCreatedAt);

        if (StringUtils.hasText(category)) {
            query.eq(Blog::getCategory, category);
        }
        if (StringUtils.hasText(keyword)) {
            query.and(w -> w.like(Blog::getTitle, keyword).or().like(Blog::getSummary, keyword));
        }

        Page<Blog> blogPage = query.page(new Page<>(page, size));
        PageVO<BlogVO> pageVO = buildPageVO(blogPage, currentUserId);
        return Result.success(pageVO);
    }

    @Override
    public Result<PageVO<BlogVO>> getMyBlogs(Long userId, Integer page, Integer size, Integer status) {
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 10;
        if (size > 50) size = 50;

        var query = this.lambdaQuery()
                .eq(Blog::getUserId, userId)
                .orderByDesc(Blog::getIsTop)
                .orderByDesc(Blog::getUpdatedAt);

        if (status != null) {
            query.eq(Blog::getStatus, status);
        }

        Page<Blog> blogPage = query.page(new Page<>(page, size));

        List<BlogVO> voList = new ArrayList<>();
        for (Blog blog : blogPage.getRecords()) {
            voList.add(convertToVO(blog, userId));
        }

        PageVO<BlogVO> pageVO = new PageVO<>();
        pageVO.setRecords(voList);
        pageVO.setTotal(blogPage.getTotal());
        pageVO.setPages(blogPage.getPages());
        pageVO.setCurrent(blogPage.getCurrent());
        pageVO.setSize(blogPage.getSize());
        pageVO.setHasNext(blogPage.hasNext());
        pageVO.setHasPrevious(blogPage.hasPrevious());

        return Result.success(pageVO);
    }

    @Override
    public Result<PageVO<BlogVO>> getUserBlogs(Long userId, Integer page, Integer size) {
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 10;
        if (size > 50) size = 50;

        var query = this.lambdaQuery()
                .eq(Blog::getUserId, userId)
                .eq(Blog::getStatus, 1)
                .orderByDesc(Blog::getIsTop)
                .orderByDesc(Blog::getCreatedAt);

        Page<Blog> blogPage = query.page(new Page<>(page, size));

        List<BlogVO> voList = new ArrayList<>();
        for (Blog blog : blogPage.getRecords()) {
            voList.add(convertToVO(blog, userId));
        }

        PageVO<BlogVO> pageVO = new PageVO<>();
        pageVO.setRecords(voList);
        pageVO.setTotal(blogPage.getTotal());
        pageVO.setPages(blogPage.getPages());
        pageVO.setCurrent(blogPage.getCurrent());
        pageVO.setSize(blogPage.getSize());
        pageVO.setHasNext(blogPage.hasNext());
        pageVO.setHasPrevious(blogPage.hasPrevious());

        return Result.success(pageVO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Integer> likeBlog(Long blogId, Long userId) {
        Blog blog = this.getById(blogId);
        if (blog == null) {
            return Result.error("博客不存在");
        }

        String key = "blog:like:" + blogId;
        Boolean isMember = redisTemplate.opsForSet().isMember(key, userId.toString());

        if (Boolean.FALSE.equals(isMember)) {
            redisTemplate.opsForSet().add(key, userId.toString());
            this.lambdaUpdate()
                    .setSql("like_count = like_count + 1")
                    .eq(Blog::getId, blogId).update();
        } else {
            redisTemplate.opsForSet().remove(key, userId.toString());
            this.lambdaUpdate()
                    .setSql("like_count = like_count - 1")
                    .eq(Blog::getId, blogId).update();
        }

        Long likeSize = redisTemplate.opsForSet().size(key);
        return Result.success(likeSize != null ? likeSize.intValue() : 0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Integer> shareBlog(Long blogId, String clientId) {
        Blog blog = this.getById(blogId);
        if (blog == null) {
            return Result.error("博客不存在");
        }

        String shareKey = "blog:share:" + blogId + ":" + clientId;
        Boolean hasShared = redisTemplate.opsForValue().setIfAbsent(shareKey, "1", java.time.Duration.ofHours(24));
        if (Boolean.TRUE.equals(hasShared)) {
            this.lambdaUpdate()
                    .setSql("share_count = share_count + 1")
                    .eq(Blog::getId, blogId).update();
        }

        return Result.success(blog.getShareCount() != null ? blog.getShareCount() + (Boolean.TRUE.equals(hasShared) ? 1 : 0) : (Boolean.TRUE.equals(hasShared) ? 1 : 0));
    }

    @Override
    public Result<String> uploadBlogImage(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.error("请选择一张图片上传");
        }
        try {
            String imageUrl = fileUploadService.uploadBlogImage(file);
            return Result.success(imageUrl);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> bookmarkBlog(Long blogId, Long userId) {
        Blog blog = this.getById(blogId);
        if (blog == null) return Result.error("博客不存在");

        LambdaQueryWrapper<BlogBookmark> qw = new LambdaQueryWrapper<>();
        qw.eq(BlogBookmark::getUserId, userId).eq(BlogBookmark::getBlogId, blogId);
        if (bookmarkMapper.selectCount(qw) > 0) {
            return Result.error("已收藏过该博客");
        }

        BlogBookmark bm = new BlogBookmark();
        bm.setUserId(userId);
        bm.setBlogId(blogId);
        bm.setCreatedAt(LocalDateTime.now());
        bookmarkMapper.insert(bm);

        this.lambdaUpdate().setSql("bookmark_count = bookmark_count + 1").eq(Blog::getId, blogId).update();
        return Result.success("收藏成功");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> removeBookmark(Long blogId, Long userId) {
        LambdaQueryWrapper<BlogBookmark> qw = new LambdaQueryWrapper<>();
        qw.eq(BlogBookmark::getUserId, userId).eq(BlogBookmark::getBlogId, blogId);
        int deleted = bookmarkMapper.delete(qw);
        if (deleted > 0) {
            this.lambdaUpdate().setSql("bookmark_count = bookmark_count - 1").eq(Blog::getId, blogId).gt(Blog::getBookmarkCount, 0).update();
        }
        return Result.success("取消收藏成功");
    }

    @Override
    public Result<PageVO<BlogVO>> getBookmarkedBlogs(Long userId, Integer page, Integer size) {
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 10;

        LambdaQueryWrapper<BlogBookmark> qw = new LambdaQueryWrapper<>();
        qw.eq(BlogBookmark::getUserId, userId).orderByDesc(BlogBookmark::getCreatedAt);
        Page<BlogBookmark> bmPage = new Page<>(page, size);
        bookmarkMapper.selectPage(bmPage, qw);

        List<BlogVO> voList = new ArrayList<>();
        for (BlogBookmark bm : bmPage.getRecords()) {
            Blog blog = this.getById(bm.getBlogId());
            if (blog != null && blog.getStatus() == 1) {
                BlogVO vo = convertToVO(blog, userId);
                vo.setHasBookmarked(true);
                voList.add(vo);
            }
        }

        PageVO<BlogVO> pageVO = new PageVO<>();
        pageVO.setRecords(voList);
        pageVO.setTotal(bmPage.getTotal());
        pageVO.setPages(bmPage.getPages());
        pageVO.setCurrent(bmPage.getCurrent());
        pageVO.setSize(bmPage.getSize());
        pageVO.setHasNext(bmPage.hasNext());
        pageVO.setHasPrevious(bmPage.hasPrevious());
        return Result.success(pageVO);
    }

    @Override
    public Result<List<BlogVO>> getHotBlogs(Integer limit) {
        if (limit == null || limit < 1) limit = 10;
        if (limit > 50) limit = 50;

        List<Blog> hotBlogs = this.lambdaQuery()
                .eq(Blog::getStatus, 1)
                .orderByDesc(Blog::getLikeCount)
                .orderByDesc(Blog::getViewCount)
                .last("LIMIT " + limit)
                .list();

        Set<Long> userIds = hotBlogs.stream().map(Blog::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty() ? Map.of() :
                userService.listByIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        List<BlogVO> voList = new ArrayList<>();
        for (Blog blog : hotBlogs) {
            voList.add(convertToVO(blog, null, userMap));
        }
        return Result.success(voList);
    }

    @Override
    public Result<List<String>> getAllTags() {
        List<Blog> blogs = this.lambdaQuery()
                .eq(Blog::getStatus, 1)
                .isNotNull(Blog::getTags)
                .ne(Blog::getTags, "")
                .select(Blog::getTags)
                .list();

        Set<String> tagSet = new LinkedHashSet<>();
        for (Blog blog : blogs) {
            if (StringUtils.hasText(blog.getTags())) {
                for (String tag : blog.getTags().split(",")) {
                    String trimmed = tag.trim();
                    if (!trimmed.isEmpty()) tagSet.add(trimmed);
                }
            }
        }
        return Result.success(new ArrayList<>(tagSet));
    }

    @Override
    public Result<PageVO<BlogVO>> getBlogsByTag(Long currentUserId, String tag, Integer page, Integer size) {
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 10;

        var query = this.lambdaQuery()
                .eq(Blog::getStatus, 1)
                .like(Blog::getTags, tag)
                .orderByDesc(Blog::getIsTop)
                .orderByDesc(Blog::getCreatedAt);

        Page<Blog> blogPage = query.page(new Page<>(page, size));
        PageVO<BlogVO> pageVO = buildPageVO(blogPage, currentUserId);
        return Result.success(pageVO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> toggleTop(Long blogId) {
        Blog blog = this.getById(blogId);
        if (blog == null) return Result.error("博客不存在");

        boolean newTop = blog.getIsTop() == null || !blog.getIsTop();
        this.lambdaUpdate()
                .eq(Blog::getId, blogId)
                .set(Blog::getIsTop, newTop)
                .update();
        return Result.success(newTop ? "已置顶" : "已取消置顶");
    }

    @Override
    public Result<List<BlogVO>> getRelatedBlogs(Long blogId, Integer limit) {
        if (limit == null || limit < 1) limit = 5;
        if (limit > 20) limit = 20;

        Blog current = this.getById(blogId);
        if (current == null) return Result.success(new ArrayList<>());

        var query = this.lambdaQuery()
                .eq(Blog::getStatus, 1)
                .ne(Blog::getId, blogId)
                .orderByDesc(Blog::getCreatedAt)
                .last("LIMIT " + limit);

        if (StringUtils.hasText(current.getCategory())) {
            query.eq(Blog::getCategory, current.getCategory());
        } else {
            return Result.success(new ArrayList<>());
        }

        List<Blog> related = query.list();
        Set<Long> userIds = related.stream().map(Blog::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty() ? Map.of() :
                userService.listByIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        List<BlogVO> voList = new ArrayList<>();
        for (Blog blog : related) {
            voList.add(convertToVO(blog, null, userMap));
        }
        return Result.success(voList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> reportBlog(Long blogId, Long userId, String reason) {
        Blog blog = this.getById(blogId);
        if (blog == null) return Result.error("博客不存在");
        if (!StringUtils.hasText(reason)) return Result.error("请填写举报原因");
        if (reason.length() > 500) return Result.error("举报原因不能超过500字");

        LambdaQueryWrapper<BlogReport> qw = new LambdaQueryWrapper<>();
        qw.eq(BlogReport::getBlogId, blogId).eq(BlogReport::getReporterId, userId);
        if (reportMapper.selectCount(qw) > 0) {
            return Result.error("您已举报过该博客");
        }

        BlogReport report = new BlogReport();
        report.setBlogId(blogId);
        report.setReporterId(userId);
        report.setReason(reason.trim());
        report.setStatus(0);
        report.setCreatedAt(LocalDateTime.now());
        reportMapper.insert(report);
        return Result.success("举报已提交，我们会尽快处理");
    }

    @Override
    public Result<List<BlogVO>> getBlogsByCategory(Long currentUserId, String category, Integer limit) {
        if (limit == null || limit < 1) limit = 5;
        if (limit > 20) limit = 20;

        List<Blog> blogs = this.lambdaQuery()
                .eq(Blog::getStatus, 1)
                .eq(Blog::getCategory, category)
                .orderByDesc(Blog::getLikeCount)
                .orderByDesc(Blog::getViewCount)
                .last("LIMIT " + limit)
                .list();

        Set<Long> userIds = blogs.stream().map(Blog::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty() ? Map.of() :
                userService.listByIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        List<BlogVO> voList = new ArrayList<>();
        for (Blog blog : blogs) {
            voList.add(convertToVO(blog, currentUserId, userMap));
        }
        return Result.success(voList);
    }

    private PageVO<BlogVO> buildPageVO(Page<Blog> blogPage, Long currentUserId) {
        Set<Long> userIds = blogPage.getRecords().stream()
                .map(Blog::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty() ? Map.of() :
                userService.listByIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        List<BlogVO> voList = new ArrayList<>();
        for (Blog blog : blogPage.getRecords()) {
            voList.add(convertToVO(blog, currentUserId, userMap));
        }

        PageVO<BlogVO> pageVO = new PageVO<>();
        pageVO.setRecords(voList);
        pageVO.setTotal(blogPage.getTotal());
        pageVO.setPages(blogPage.getPages());
        pageVO.setCurrent(blogPage.getCurrent());
        pageVO.setSize(blogPage.getSize());
        pageVO.setHasNext(blogPage.hasNext());
        pageVO.setHasPrevious(blogPage.hasPrevious());
        return pageVO;
    }

    private BlogVO convertToVO(Blog blog, Long currentUserId) {
        return convertToVO(blog, currentUserId, null);
    }

    private BlogVO convertToVO(Blog blog, Long currentUserId, Map<Long, User> userMap) {
        BlogVO vo = new BlogVO();
        vo.setId(blog.getId());
        vo.setUserId(blog.getUserId());
        vo.setTitle(blog.getTitle());
        vo.setContent(blog.getContent());
        vo.setCoverImage(blog.getCoverImage());
        vo.setSummary(blog.getSummary());
        vo.setCategory(blog.getCategory());
        vo.setStatus(blog.getStatus());
        vo.setViewCount(blog.getViewCount());
        vo.setLikeCount(blog.getLikeCount());
        vo.setShareCount(blog.getShareCount());
        vo.setBookmarkCount(blog.getBookmarkCount());
        vo.setIsTop(blog.getIsTop());
        vo.setCreatedAt(blog.getCreatedAt());
        vo.setUpdatedAt(blog.getUpdatedAt());

        if (StringUtils.hasText(blog.getTags())) {
            vo.setTags(Arrays.asList(blog.getTags().split(",")));
        } else {
            vo.setTags(new ArrayList<>());
        }

        if (blog.getUserId() != null) {
            User author = (userMap != null) ? userMap.get(blog.getUserId()) : userService.getById(blog.getUserId());
            if (author != null) {
                vo.setAuthorName(author.getNickname() != null ? author.getNickname() : "萌友");
                vo.setAuthorAvatar(author.getAvatar());
            }
        }

        boolean hasLiked = false;
        if (currentUserId != null) {
            String redisKey = "blog:like:" + blog.getId();
            hasLiked = Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(redisKey, currentUserId.toString()));
        }
        vo.setHasLiked(hasLiked);

        boolean hasBookmarked = false;
        if (currentUserId != null) {
            LambdaQueryWrapper<BlogBookmark> bw = new LambdaQueryWrapper<>();
            bw.eq(BlogBookmark::getUserId, currentUserId).eq(BlogBookmark::getBlogId, blog.getId());
            hasBookmarked = bookmarkMapper.selectCount(bw) > 0;
        }
        vo.setHasBookmarked(hasBookmarked);

        return vo;
    }
}
