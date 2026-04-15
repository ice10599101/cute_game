package com.ice.cute_game.config;

import com.ice.cute_game.interceptor.AdminInterceptor;
import com.ice.cute_game.interceptor.JwtInterceptor;
import com.ice.cute_game.interceptor.RateLimitInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private JwtInterceptor jwtInterceptor;

    @Autowired
    private AdminInterceptor adminInterceptor;

    @Autowired
    private RateLimitInterceptor rateLimitInterceptor;

    @Value("${dromara.x-file-storage.local-plus[0].storage-path:./uploads/}")
    private String localUploadPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String absolutePath = new java.io.File(localUploadPath).getAbsolutePath();
        if (!absolutePath.endsWith(java.io.File.separator)) {
            absolutePath += java.io.File.separator;
        }
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + absolutePath);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/api/**")
                .order(0);

        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/auth/**",
                        "/api/init/**",
                        "/api/task/initialize",
                        "/api/game/leaderboard",
                        "/api/game/list",
                        "/api/game/hot-list",
                        "/api/game/detail",
                        "/api/game-statistics/**",
                        "/api/game-rating/stats/**",
                        "/api/game-rating/list/**",
                        "/api/post/all-list",
                        "/api/post/comments",
                        "/api/announcement/list",
                        "/api/announcement/detail",
                        "/api/user/public-*",
                        "/api/user/info/*",
                        "/api/user/list",
                        "/api/common/statistics",
                        "/api/board/public",
                        "/api/board/list",
                        "/api/competition/list",
                        "/api/competition/leaderboard",
                        "/api/competition/active",
                        "/api/competition/detail",
                        "/api/game-score/leaderboard",
                        "/api/blog/list",
                        "/api/blog/detail/**",
                        "/api/blog/comments",
                        "/api/blog/user-list",
                        "/api/blog/hot",
                        "/api/blog/tags",
                        "/api/blog/tag/**",
                        "/api/blog/related/**",
                        "/api/blog/rss",
                        "/api/blog/share",
                        "/api/stock/dates",
                        "/api/stock/overview",
                        "/api/stock/search",
                        "/api/stock/kline",
                        "/api/stock/intraday-changes",
                        "/api/stock/limit-up",
                        "/api/stock/limit-down",
                        "/api/stock/previous-limit-up",
                        "/api/stock/sectors",
                        "/api/stock/capital-flow",
                        "/api/stock/index-quotes",
                        "/api/stock/dragon-tiger",
                        "/api/stock/dragon-tiger-statistic",
                        "/api/stock/sector-heatmap",
                        "/api/stock/stock-diagnosis",
                        "/api/stock/individual-fund-flow",
                        "/api/stock/margin-trading",
                        "/api/stock/block-trade",
                        "/api/stock/strong-pool",
                        "/api/stock/market-sentiment",
                        "/local-plus/**",
                        "/uploads/**",
                        "/doc.html",
                        "/webjars/**",
                        "/v3/api-docs/**",
                        "/favicon.ico"
                )
                .order(1);

        registry.addInterceptor(adminInterceptor)
                .addPathPatterns("/api/**")
                .order(2);
    }
}
