package com.ice.cute_game.utils;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class UserContext {

    public static Long getCurrentUserId(HttpServletRequest request) {
        return getUserId(request, null);
    }

    public static Long getUserId(HttpServletRequest request, Long fallbackId) {
        if (fallbackId != null) {
            return fallbackId;
        }

        Object userIdAttr = request.getAttribute("userId");
        if (userIdAttr != null) {
            try {
                return Long.parseLong(userIdAttr.toString());
            } catch (NumberFormatException e) {
                log.warn("request attribute 中的 userId 格式错误: {}", userIdAttr);
                return null;
            }
        }

        log.debug("未能从请求中获取用户 ID");
        return null;
    }

    public static String getCurrentUsername(HttpServletRequest request) {
        Object usernameAttr = request.getAttribute("username");
        if (usernameAttr != null) {
            return usernameAttr.toString();
        }
        return null;
    }
}
