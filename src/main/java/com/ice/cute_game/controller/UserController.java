package com.ice.cute_game.controller;

import com.ice.cute_game.entity.PageVO;
import com.ice.cute_game.entity.Result;
import com.ice.cute_game.entity.User;
import com.ice.cute_game.entity.UserPublicProfileVO;
import com.ice.cute_game.entity.UserUpdateDTO;
import com.ice.cute_game.service.UserService;
import com.ice.cute_game.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
@Tag(name = "用户中心", description = "处理用户资料修改、头像上传、密码管理等核心操作")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Operation(summary = "获取当前用户信息", description = "根据请求头中的 Token 自动识别并返回数据库中最新的用户完整资料")
    @GetMapping("/info")
    public Result<User> getInfo(HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) {
            return Result.error("未找到登录信息，请重新登录小镇！");
        }

        // 2. 查询数据库
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在，请检查账号状态");
        }

        // 3. 返回标准 Result 包裹的数据
        return Result.success(user);
    }

    @Operation(summary = "修改密码", description = "验证旧密码后，对新密码进行 BCrypt 加密存储")
    @PostMapping("/update-password")
    public Result<?> updatePassword(
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {

        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");
        if (oldPassword == null || oldPassword.isBlank() || newPassword == null || newPassword.isBlank()) {
            return Result.error("旧密码和新密码不能为空");
        }

        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");

        User user = userService.getById(userId);
        if (user == null) return Result.error("用户不存在");

        // 校验旧密码
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            return Result.error("原密码输入错误，请重试！");
        }

        // 更新加密后的新密码
        String encodedNewPassword = passwordEncoder.encode(newPassword);
        userService.lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getPassword, encodedNewPassword)
                .update();

        return Result.success("密码修改成功！下次请使用新密码登录。");
    }

    @Operation(summary = "修改个人资料", description = "更新昵称、性别、签名、职业、地区等信息")
    @PostMapping("/update")
    public Result<?> updateProfile(@RequestBody UserUpdateDTO dto, HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");

        return userService.updateProfile(userId, dto);
    }

    @Operation(summary = "上传/修改头像", description = "支持 MultipartFile 格式上传，返回存储后的图片 Web 访问路径")
    @PostMapping("/upload-avatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        Long userId = UserContext.getCurrentUserId(request);
        if (userId == null) return Result.error("请先登录！");

        return userService.uploadAvatar(userId, file);
    }

    @Operation(summary = "获取用户列表", description = "分页获取用户的基本信息列表，支持搜索")
    @GetMapping("/list")
    public Result<PageVO<User>> getUserList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword) {
        
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<User> queryWrapper = new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            queryWrapper.and(w -> w
                .like(User::getNickname, keyword)
                .or()
                .like(User::getUsername, keyword)
            );
        }
        queryWrapper.orderByDesc(User::getId);
        
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<User> pageObj = 
            new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size);
        
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<User> resultPage = userService.page(pageObj, queryWrapper);
        
        PageVO<User> pageVO = new PageVO<>();
        pageVO.setRecords(resultPage.getRecords());
        pageVO.setTotal(resultPage.getTotal());
        pageVO.setPages(resultPage.getPages());
        pageVO.setCurrent(resultPage.getCurrent());
        pageVO.setSize(resultPage.getSize());
        pageVO.setHasNext(resultPage.hasNext());
        pageVO.setHasPrevious(resultPage.hasPrevious());
        
        return Result.success(pageVO);
    }

    @Operation(summary = "获取用户公开信息", description = "根据用户ID获取用户的公开资料")
    @GetMapping("/info/{userId}")
    public Result<UserPublicProfileVO> getUserPublicInfo(@PathVariable Long userId) {
        return userService.getUserPublicProfile(userId);
    }

}