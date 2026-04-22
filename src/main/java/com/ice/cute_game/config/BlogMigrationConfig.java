package com.ice.cute_game.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@Slf4j
public class BlogMigrationConfig {

    @Bean
    public CommandLineRunner blogMigrationRunner(JdbcTemplate jdbcTemplate) {
        return unused -> {
            addColumnIfNotExists(jdbcTemplate, "blog", "share_count",
                    "ALTER TABLE `blog` ADD COLUMN `share_count` INT NOT NULL DEFAULT 0 COMMENT '分享数' AFTER `like_count`");

            addColumnIfNotExists(jdbcTemplate, "blog", "bookmark_count",
                    "ALTER TABLE `blog` ADD COLUMN `bookmark_count` INT NOT NULL DEFAULT 0 COMMENT '收藏数' AFTER `share_count`");

            addColumnIfNotExists(jdbcTemplate, "blog", "is_top",
                    "ALTER TABLE `blog` ADD COLUMN `is_top` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否置顶' AFTER `bookmark_count`");

            createTableIfNotExists(jdbcTemplate, "blog_comment",
                    "CREATE TABLE `blog_comment` (" +
                            "`id` BIGINT NOT NULL AUTO_INCREMENT, " +
                            "`blog_id` BIGINT NOT NULL, " +
                            "`user_id` BIGINT NOT NULL, " +
                            "`parent_id` BIGINT DEFAULT NULL, " +
                            "`reply_to_user_id` BIGINT DEFAULT NULL, " +
                            "`content` VARCHAR(1000) NOT NULL, " +
                            "`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                            "PRIMARY KEY (`id`), " +
                            "KEY `idx_blog_id` (`blog_id`), " +
                            "KEY `idx_parent_id` (`parent_id`), " +
                            "KEY `idx_user_id` (`user_id`)" +
                            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

            createTableIfNotExists(jdbcTemplate, "blog_bookmark",
                    "CREATE TABLE `blog_bookmark` (" +
                            "`id` BIGINT NOT NULL AUTO_INCREMENT, " +
                            "`user_id` BIGINT NOT NULL, " +
                            "`blog_id` BIGINT NOT NULL, " +
                            "`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                            "PRIMARY KEY (`id`), " +
                            "UNIQUE KEY `uk_user_blog` (`user_id`, `blog_id`), " +
                            "KEY `idx_user_id` (`user_id`)" +
                            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

            createTableIfNotExists(jdbcTemplate, "blog_report",
                    "CREATE TABLE `blog_report` (" +
                            "`id` BIGINT NOT NULL AUTO_INCREMENT, " +
                            "`blog_id` BIGINT NOT NULL, " +
                            "`reporter_id` BIGINT NOT NULL, " +
                            "`reason` VARCHAR(500) NOT NULL, " +
                            "`status` INT NOT NULL DEFAULT 0 COMMENT '0-待处理 1-已处理', " +
                            "`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                            "PRIMARY KEY (`id`), " +
                            "KEY `idx_blog_id` (`blog_id`), " +
                            "KEY `idx_reporter_id` (`reporter_id`)" +
                            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

            addColumnIfNotExists(jdbcTemplate, "user_task_record", "reward_claimed",
                    "ALTER TABLE `user_task_record` ADD COLUMN `reward_claimed` TINYINT(1) DEFAULT NULL COMMENT '奖励是否已领取'");

            addColumnIfNotExists(jdbcTemplate, "blog_comment", "like_count",
                    "ALTER TABLE `blog_comment` ADD COLUMN `like_count` INT NOT NULL DEFAULT 0 COMMENT '点赞数' AFTER `content`");

            createTableIfNotExists(jdbcTemplate, "file_info",
                    "CREATE TABLE `file_info` (" +
                            "`id` VARCHAR(64) NOT NULL, " +
                            "`url` VARCHAR(1024) NOT NULL, " +
                            "`size` BIGINT DEFAULT NULL, " +
                            "`filename` VARCHAR(255) DEFAULT NULL, " +
                            "`original_filename` VARCHAR(255) DEFAULT NULL, " +
                            "`base_path` VARCHAR(255) DEFAULT NULL, " +
                            "`path` VARCHAR(255) DEFAULT NULL, " +
                            "`ext` VARCHAR(32) DEFAULT NULL, " +
                            "`content_type` VARCHAR(128) DEFAULT NULL, " +
                            "`platform` VARCHAR(64) DEFAULT NULL, " +
                            "`th_url` VARCHAR(1024) DEFAULT NULL, " +
                            "`th_filename` VARCHAR(255) DEFAULT NULL, " +
                            "`th_size` BIGINT DEFAULT NULL, " +
                            "`th_content_type` VARCHAR(128) DEFAULT NULL, " +
                            "`object_id` VARCHAR(64) DEFAULT NULL, " +
                            "`object_type` VARCHAR(64) DEFAULT NULL, " +
                            "`upload_id` VARCHAR(128) DEFAULT NULL, " +
                            "`upload_status` INT DEFAULT NULL, " +
                            "`create_time` DATETIME DEFAULT CURRENT_TIMESTAMP, " +
                            "PRIMARY KEY (`id`), " +
                            "UNIQUE KEY `uk_url` (`url`(500)), " +
                            "KEY `idx_platform` (`platform`)" +
                            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

            try {
                String extra = jdbcTemplate.queryForObject(
                        "SELECT EXTRA FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'blog' AND COLUMN_NAME = 'updated_at'",
                        String.class);
                if (extra != null && extra.contains("on update CURRENT_TIMESTAMP")) {
                    jdbcTemplate.execute("ALTER TABLE `blog` MODIFY COLUMN `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间'");
                    log.info("已移除 blog.updated_at 的 ON UPDATE CURRENT_TIMESTAMP");
                }
            } catch (Exception e) {
                log.warn("updated_at迁移检查失败: {}", e.getMessage());
            }
        };
    }

    private void addColumnIfNotExists(JdbcTemplate jt, String table, String column, String alterSql) {
        try {
            Integer count = jt.queryForObject(
                    "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                    Integer.class, table, column);
            boolean exists = count != null && count > 0;
            if (!exists) {
                jt.execute(alterSql);
                log.info("已添加 {}.{} 字段", table, column);
            }
        } catch (Exception e) {
            log.warn("添加 {}.{} 字段失败: {}", table, column, e.getMessage());
        }
    }

    private void createTableIfNotExists(JdbcTemplate jt, String table, String createSql) {
        try {
            Integer count = jt.queryForObject(
                    "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?",
                    Integer.class, table);
            boolean exists = count != null && count > 0;
            if (!exists) {
                jt.execute(createSql);
                log.info("已创建 {} 表", table);
            }
        } catch (Exception e) {
            log.warn("创建 {} 表失败: {}", table, e.getMessage());
        }
    }
}
