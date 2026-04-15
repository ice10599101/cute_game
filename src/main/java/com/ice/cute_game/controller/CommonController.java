package com.ice.cute_game.controller;

import com.ice.cute_game.entity.Result;
import com.ice.cute_game.service.CommonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/common")
@Tag(name = "通用工具", description = "文件上传等通用接口")
public class CommonController {

    @Autowired
    private CommonService commonService;

    @Operation(summary = "通用文件上传", description = "支持 jpg/png/gif，限制 5MB")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<String> upload(@RequestParam("file") MultipartFile file) {

        return commonService.uploadFile(file);
    }

    @Operation(summary = "获取统计数据", description = "获取小镇居民、精选游戏和萌友动态的数量")
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics() {
        return commonService.getStatistics();
    }
}