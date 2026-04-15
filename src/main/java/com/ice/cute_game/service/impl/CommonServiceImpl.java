package com.ice.cute_game.service.impl;

import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.CommonService;
import com.ice.cute_game.service.FileUploadService;
import com.ice.cute_game.service.UserService;
import com.ice.cute_game.service.GameService;
import com.ice.cute_game.service.PostService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@Service
public class CommonServiceImpl implements CommonService {

    @Autowired
    private UserService userService;

    @Autowired
    private GameService gameService;

    @Autowired
    private PostService postService;

    @Autowired
    private FileUploadService fileUploadService;

    @Override
    public Result<String> uploadFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.error("上传文件不能为空");
        }
        try {
            String url = fileUploadService.uploadCommon(file);
            return Result.success(url);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @Override
    public Result<Map<String, Object>> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        long userCount = userService.count();
        stats.put("userCount", userCount);
        long gameCount = gameService.count();
        stats.put("gameCount", gameCount);
        long postCount = postService.count();
        stats.put("postCount", postCount);
        return Result.success(stats);
    }
}