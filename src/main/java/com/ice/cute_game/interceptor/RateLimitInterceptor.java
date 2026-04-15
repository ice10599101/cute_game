package com.ice.cute_game.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Value("${app.rate-limit.enabled:true}")
    private boolean rateLimitEnabled;

    @Value("${app.rate-limit.default-limit:100}")
    private int defaultLimit;

    @Value("${app.rate-limit.default-period:60}")
    private int defaultPeriod;

    @Value("${app.rate-limit.safe-uris:/api/mention/unread-count,/api/game-rating/stats/,/api/wheel/}")
    private String safeUrisConfig;

    private List<String> SAFE_URIS = Arrays.asList(
        "/api/mention/unread-count",
        "/api/game-rating/stats/",
        "/api/wheel/"
    );

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!rateLimitEnabled) {
            return true;
        }

        String uri = request.getRequestURI();
        for (String safeUri : SAFE_URIS) {
            if (uri.startsWith(safeUri)) {
                return true;
            }
        }

        String ip = getClientIp(request);
        String key = "rate_limit:" + ip + ":" + uri;

        String countStr = redisTemplate.opsForValue().get(key);
        int count = countStr == null ? 0 : Integer.parseInt(countStr);

        if (count >= defaultLimit) {
            response.setStatus(429);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":429,\"message\":\"请求过于频繁，请稍后再试！\"}");
            return false;
        }

        if (count == 0) {
            redisTemplate.opsForValue().set(key, "1", defaultPeriod, TimeUnit.SECONDS);
        } else {
            redisTemplate.opsForValue().increment(key);
        }

        return true;
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
