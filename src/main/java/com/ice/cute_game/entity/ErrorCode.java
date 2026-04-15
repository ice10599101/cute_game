package com.ice.cute_game.entity;

import lombok.Getter;

@Getter
public enum ErrorCode {
    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未授权，请先登录"),
    FORBIDDEN(403, "没有权限访问该资源"),
    NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "请求方法不允许"),
    CONFLICT(409, "资源冲突"),
    INTERNAL_ERROR(500, "服务器内部错误"),
    SERVICE_UNAVAILABLE(503, "服务暂不可用"),
    
    USER_NOT_FOUND(1001, "用户不存在"),
    USER_ALREADY_EXISTS(1002, "用户已存在"),
    PASSWORD_ERROR(1003, "密码错误"),
    TOKEN_EXPIRED(1004, "Token已过期"),
    TOKEN_INVALID(1005, "Token无效"),
    
    FILE_UPLOAD_ERROR(2001, "文件上传失败"),
    FILE_TYPE_NOT_ALLOWED(2002, "文件类型不允许"),
    FILE_SIZE_EXCEEDED(2003, "文件大小超出限制"),
    
    GAME_NOT_FOUND(3001, "游戏不存在"),
    SCORE_UPLOAD_ERROR(3002, "分数上传失败"),
    
    POST_NOT_FOUND(4001, "帖子不存在"),
    COMMENT_NOT_FOUND(4002, "评论不存在"),
    
    MESSAGE_SEND_ERROR(5001, "消息发送失败"),
    USER_BLOCKED(5002, "用户已被拉黑");

    private final Integer code;
    private final String message;

    ErrorCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
