package com.ice.cute_game.interceptor;

import com.ice.cute_game.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.ArrayList;
import java.util.List;

@Component
public class JwtInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtils jwtUtils;

    // 不需要token的路径
    private final List<String> excludedPaths = new ArrayList<>();

    public JwtInterceptor() {
        excludedPaths.add("/api/auth/");
        excludedPaths.add("/api/game/leaderboard");
        excludedPaths.add("/api/game/list");
        excludedPaths.add("/api/game/detail");
        excludedPaths.add("/api/game/hot-list");
        excludedPaths.add("/api/game-statistics/");
        excludedPaths.add("/api/game-rating/stats/");
        excludedPaths.add("/api/game-rating/list/");
        excludedPaths.add("/api/post/all-list");
        excludedPaths.add("/api/post/comments");
        excludedPaths.add("/api/announcement/list");
        excludedPaths.add("/api/announcement/detail");
        excludedPaths.add("/api/user/public-profile");
        excludedPaths.add("/api/user/public-stats");
        excludedPaths.add("/api/user/info/");
        excludedPaths.add("/api/common/statistics");
        excludedPaths.add("/api/board/public");
        excludedPaths.add("/api/board/list");
        excludedPaths.add("/api/competition/list");
        excludedPaths.add("/api/competition/leaderboard");
        excludedPaths.add("/api/game-score/leaderboard");
        excludedPaths.add("/api/blog/list");
        excludedPaths.add("/api/blog/detail/");
        excludedPaths.add("/api/blog/comments");
        excludedPaths.add("/api/blog/user-list");
        excludedPaths.add("/api/blog/hot");
        excludedPaths.add("/api/blog/tags");
        excludedPaths.add("/api/blog/tag/");
        excludedPaths.add("/api/blog/related/");
        excludedPaths.add("/api/blog/rss");
        excludedPaths.add("/api/stock/dates");
        excludedPaths.add("/api/stock/overview");
        excludedPaths.add("/api/stock/search");
        excludedPaths.add("/api/stock/kline");
        excludedPaths.add("/api/stock/intraday-changes");
        excludedPaths.add("/api/stock/limit-up");
        excludedPaths.add("/api/stock/limit-down");
        excludedPaths.add("/api/stock/previous-limit-up");
        excludedPaths.add("/api/stock/sectors");
        excludedPaths.add("/api/stock/capital-flow");
        excludedPaths.add("/api/stock/index-quotes");
        excludedPaths.add("/api/stock/dragon-tiger");
        excludedPaths.add("/api/stock/dragon-tiger-statistic");
        excludedPaths.add("/api/stock/sector-heatmap");
        excludedPaths.add("/api/stock/stock-diagnosis");
        excludedPaths.add("/api/stock/individual-fund-flow");
        excludedPaths.add("/api/stock/margin-trading");
        excludedPaths.add("/api/stock/block-trade");
        excludedPaths.add("/api/stock/strong-pool");
        excludedPaths.add("/api/stock/market-sentiment");
        excludedPaths.add("/doc.html");
        excludedPaths.add("/webjars/");
        excludedPaths.add("/v3/api-docs/");
        excludedPaths.add("/favicon.ico");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {


        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }

        // 2. 检查是否在排除路径中
        String requestUri = request.getRequestURI();
        for (String path : excludedPaths) {
            if (requestUri.startsWith(path)) {
                return true;
            }
        }

        // 3. 从请求头获取 Authorization
        String authHeader = request.getHeader("Authorization");

        // 4. 检查格式
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.setStatus(401);
            return false;
        }

        String token = authHeader.substring(7);

        try {
            Claims claims = jwtUtils.parseToken(token);
            request.setAttribute("userId", claims.get("userId", Long.class));
            request.setAttribute("username", claims.getSubject());
            return true;
        } catch (Exception e) {
            response.setStatus(401);
            return false;
        }
    }
}