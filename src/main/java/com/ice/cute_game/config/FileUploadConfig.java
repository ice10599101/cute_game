package com.ice.cute_game.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.multipart.MultipartResolver;
import org.springframework.web.multipart.support.StandardServletMultipartResolver;

import jakarta.servlet.MultipartConfigElement;

@Configuration
public class FileUploadConfig {

    @Value("${spring.servlet.multipart.max-file-size:10MB}")
    private String maxFileSize;

    @Bean
    public MultipartResolver multipartResolver() {
        return new StandardServletMultipartResolver();
    }

    @Bean
    public MultipartConfigElement multipartConfigElement() {
        long maxSize = parseSize(maxFileSize);
        return new MultipartConfigElement(
                System.getProperty("java.io.tmpdir"),
                (int) maxSize,
                (int) maxSize * 2,
                (int) maxSize / 2
        );
    }

    private long parseSize(String size) {
        if (size == null) return 10 * 1024 * 1024;
        size = size.toUpperCase().trim();
        if (size.endsWith("MB")) return Long.parseLong(size.replace("MB", "")) * 1024 * 1024;
        if (size.endsWith("KB")) return Long.parseLong(size.replace("KB", "")) * 1024;
        return Long.parseLong(size);
    }
}
