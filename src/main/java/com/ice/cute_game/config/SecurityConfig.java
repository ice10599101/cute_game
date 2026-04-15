package com.ice.cute_game.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/game/leaderboard").permitAll()
                        .requestMatchers("/api/game/list").permitAll()
                        .requestMatchers("/api/game/detail").permitAll()
                        .requestMatchers("/api/game-statistics/**").permitAll()
                        .requestMatchers("/api/post/all-list").permitAll()
                        .requestMatchers("/api/post/comments").permitAll()
                        .requestMatchers("/api/announcement/list").permitAll()
                        .requestMatchers("/api/announcement/detail").permitAll()
                        .requestMatchers("/api/user/public-*").permitAll()
                        .requestMatchers("/api/user/info/*").permitAll()
                        .requestMatchers("/api/user/list").permitAll()
                        .requestMatchers("/api/common/statistics").permitAll()
                        .requestMatchers("/api/board/public").permitAll()
                        .requestMatchers("/api/board/list").permitAll()
                        .requestMatchers("/api/game/hot-list").permitAll()
                        .requestMatchers("/api/competition/list").permitAll()
                        .requestMatchers("/api/competition/leaderboard").permitAll()
                        .requestMatchers("/api/competition/active").permitAll()
                        .requestMatchers("/api/competition/detail").permitAll()
                        .requestMatchers("/api/game-score/leaderboard").permitAll()
                        .requestMatchers("/api/game-rating/stats/**").permitAll()
                        .requestMatchers("/api/game-rating/list/**").permitAll()
                        .requestMatchers("/api/blog/list").permitAll()
                        .requestMatchers("/api/blog/detail/**").permitAll()
                        .requestMatchers("/api/blog/comments").permitAll()
                        .requestMatchers("/api/blog/user-list").permitAll()
                        .requestMatchers("/api/blog/hot").permitAll()
                        .requestMatchers("/api/blog/tags").permitAll()
                        .requestMatchers("/api/blog/tag/**").permitAll()
                        .requestMatchers("/api/blog/related/**").permitAll()
                        .requestMatchers("/api/blog/rss").permitAll()
                        .requestMatchers("/api/blog/share").permitAll()
                        .requestMatchers("/api/stock/dates").permitAll()
                        .requestMatchers("/api/stock/overview").permitAll()
                        .requestMatchers("/api/stock/search").permitAll()
                        .requestMatchers("/api/stock/kline").permitAll()
                        .requestMatchers("/api/stock/intraday-changes").permitAll()
                        .requestMatchers("/api/stock/limit-up").permitAll()
                        .requestMatchers("/api/stock/limit-down").permitAll()
                        .requestMatchers("/api/stock/previous-limit-up").permitAll()
                        .requestMatchers("/api/stock/sectors").permitAll()
                        .requestMatchers("/api/stock/capital-flow").permitAll()
                        .requestMatchers("/api/stock/index-quotes").permitAll()
                        .requestMatchers("/api/stock/dragon-tiger").permitAll()
                        .requestMatchers("/api/stock/dragon-tiger-statistic").permitAll()
                        .requestMatchers("/api/stock/sector-heatmap").permitAll()
                        .requestMatchers("/api/stock/stock-diagnosis").permitAll()
                        .requestMatchers("/api/stock/individual-fund-flow").permitAll()
                        .requestMatchers("/api/stock/margin-trading").permitAll()
                        .requestMatchers("/api/stock/block-trade").permitAll()
                        .requestMatchers("/api/stock/strong-pool").permitAll()
                        .requestMatchers("/api/stock/market-sentiment").permitAll()
                        .requestMatchers("/local-plus/**").permitAll()
                        .requestMatchers("/uploads/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        
        List<String> origins = Arrays.asList(allowedOrigins.split(","));
        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);
        configuration.setExposedHeaders(Arrays.asList("Authorization", "Refresh-Token", "Content-Disposition"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
