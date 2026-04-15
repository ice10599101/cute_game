package com.ice.cute_game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("blog_report")
public class BlogReport {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long blogId;
    private Long reporterId;
    private String reason;
    private Integer status;
    private LocalDateTime createdAt;
}
