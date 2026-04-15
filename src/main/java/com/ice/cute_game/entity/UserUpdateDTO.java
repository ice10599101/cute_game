package com.ice.cute_game.entity;

import lombok.Data;

@Data
public class UserUpdateDTO {
    private String nickname;
    private Integer gender;
    private String region;
    private String job;
    private String signature;
    private String birthday;
    private String avatar;
    private String email;
}
