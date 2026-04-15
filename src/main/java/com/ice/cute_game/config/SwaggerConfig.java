package com.ice.cute_game.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.parameters.Parameter;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI cuteGameOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("萌友小镇 - 核心 API 文档")
                        .description("基于 Spring Boot 3 & Knife4j 构建的游戏社交后端")
                        .version("v1.0"));
    }

    @Bean
    public GroupedOpenApi publicApi() {
        return GroupedOpenApi.builder()
                .group("萌友小镇-API")
                .pathsToMatch("/api/**")
                .addOperationCustomizer(globalHeaderCustomizer())
                .build();
    }

    // 🌟 全局 Header 注入器
    @Bean
    public OperationCustomizer globalHeaderCustomizer() {
        return (operation, handlerMethod) -> {
            operation.addParametersItem(
                    new Parameter()
                            .in("header") // 明确指定放在请求头
                            .name("Authorization") // 参数名
                            .description("身份认证 Token (请带上 Bearer 前缀)")
                            .required(false) // 设为 false，防止登录注册接口报错
            );
            return operation;
        };
    }
}