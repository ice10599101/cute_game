package com.ice.cute_game.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    @JsonIgnore
    private String password;
    private String nickname;
    private String email;

    private Integer gender;
    private LocalDate birthday;
    private String region;
    private String job;
    private String signature;
    private String avatar;
    private Integer coins;
    private LocalDateTime createdAt;
    private Integer signInDays;
    private LocalDateTime lastSignInTime;
    private Integer role;
    private LocalDateTime lastLuckDrawTime;
    private Integer status;
}