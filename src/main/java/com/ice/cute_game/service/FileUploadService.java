package com.ice.cute_game.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.ObjectMetadata;
import com.aliyun.oss.model.PutObjectResult;
import lombok.extern.slf4j.Slf4j;
import org.dromara.x.file.storage.core.FileStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class FileUploadService {

    private static final List<String> ALLOWED_IMAGE_TYPES = Arrays.asList("jpg", "jpeg", "png", "gif", "webp");
    private static final long MAX_IMAGE_SIZE = 10 * 1024 * 1024;

    @Autowired(required = false)
    private OSS ossClient;

    @Value("${dromara.x-file-storage.aliyun-oss[0].bucket-name:}")
    private String bucketName;

    @Value("${dromara.x-file-storage.aliyun-oss[0].domain:}")
    private String domain;

    @Value("${dromara.x-file-storage.aliyun-oss[0].base-path:}")
    private String basePath;

    @Autowired
    private FileStorageService fileStorageService;

    public String uploadAvatar(MultipartFile file) throws IOException {
        return uploadImage(file);
    }

    public String uploadCommon(MultipartFile file) throws IOException {
        return uploadImage(file);
    }

    public String uploadPostImage(MultipartFile file) throws IOException {
        return uploadImage(file);
    }

    public String uploadBlogImage(MultipartFile file) throws IOException {
        return uploadImage(file);
    }

    public String uploadImage(MultipartFile file, String category) throws IOException {
        return uploadImage(file);
    }

    public String uploadImage(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件不能为空");
        }

        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf(".") + 1).toLowerCase();
        }

        if (!ALLOWED_IMAGE_TYPES.contains(extension)) {
            throw new IllegalArgumentException("不支持的图片格式，仅支持: " + String.join(", ", ALLOWED_IMAGE_TYPES));
        }

        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new IllegalArgumentException("图片大小不能超过10MB");
        }

        if (ossClient != null && bucketName != null && !bucketName.isBlank()) {
            return uploadViaOssSdk(file, extension);
        }

        return uploadViaFileStorage(file);
    }

    private String uploadViaOssSdk(MultipartFile file, String extension) throws IOException {
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String fileName = basePath + datePath + "/" + UUID.randomUUID().toString().replace("-", "") + "." + extension;

        try (InputStream inputStream = file.getInputStream()) {
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(file.getSize());
            metadata.setContentType(file.getContentType());

            PutObjectResult result = ossClient.putObject(bucketName, fileName, inputStream, metadata);
            log.info("OSS SDK上传成功: bucket={}, key={}, etag={}", bucketName, fileName, result.getETag());
        } catch (Exception e) {
            log.error("OSS SDK上传失败: bucket={}, key={}, error={}", bucketName, fileName, e.getMessage(), e);
            throw new IOException("文件上传失败: " + e.getMessage(), e);
        }

        return domain + fileName;
    }

    private String uploadViaFileStorage(MultipartFile file) throws IOException {
        try {
            String url = fileStorageService.of(file).upload().getUrl();
            log.info("X File Storage上传成功: url={}", url);
            return url;
        } catch (Exception e) {
            log.error("X File Storage上传失败: error={}", e.getMessage(), e);
            throw new IOException("文件上传失败: " + e.getMessage(), e);
        }
    }

    public void deleteFile(String fileUrl) {
        if (fileUrl == null || fileUrl.isBlank()) return;

        if (ossClient != null && domain != null && !domain.isBlank()) {
            try {
                String key = fileUrl.replace(domain, "");
                if (key.startsWith("/")) key = key.substring(1);
                ossClient.deleteObject(bucketName, key);
                log.info("OSS SDK删除成功: bucket={}, key={}", bucketName, key);
                return;
            } catch (Exception e) {
                log.warn("OSS SDK删除失败，尝试FileStorageService: {}", e.getMessage());
            }
        }

        try {
            fileStorageService.delete(fileUrl);
        } catch (Exception ex) {
            log.warn("FileStorageService删除也失败: {}", ex.getMessage());
        }
    }
}
