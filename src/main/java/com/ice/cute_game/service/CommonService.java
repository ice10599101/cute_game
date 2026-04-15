package com.ice.cute_game.service;

import com.ice.cute_game.entity.Result;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

public interface CommonService {
    /**
     * 通用文件上传逻辑
     */
    Result<String> uploadFile(MultipartFile file);

    /**
     * 获取统计数据
     */
    Result<Map<String, Object>> getStatistics();
}