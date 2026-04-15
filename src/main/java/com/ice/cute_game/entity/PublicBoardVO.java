package com.ice.cute_game.entity;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class PublicBoardVO {
    private Long id;
    private String content;     // 留言内容
    private String nickname;    // 留言者昵称
    private String username;    // 留言者账号 (备用)
    private String avatar;      // 留言者头像路径
    private LocalDateTime createdAt;
}
