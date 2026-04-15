package com.ice.cute_game.config;

import com.aliyun.oss.ClientBuilderConfiguration;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class OssConfig {

    @Bean(destroyMethod = "shutdown")
    @ConditionalOnExpression("!'${dromara.x-file-storage.aliyun-oss[0].access-key:}'.isEmpty() && !'${dromara.x-file-storage.aliyun-oss[0].secret-key:}'.isEmpty()")
    public OSS aliyunOssClient(
            @Value("${dromara.x-file-storage.aliyun-oss[0].end-point}") String endPoint,
            @Value("${dromara.x-file-storage.aliyun-oss[0].access-key}") String accessKey,
            @Value("${dromara.x-file-storage.aliyun-oss[0].secret-key}") String secretKey) {

        ClientBuilderConfiguration config = new ClientBuilderConfiguration();
        config.setConnectionTimeout(30000);
        config.setSocketTimeout(120000);
        config.setRequestTimeout(300000);
        config.setConnectionRequestTimeout(30000);
        config.setMaxConnections(200);
        config.setConnectionTTL(60000);
        config.setMaxErrorRetry(3);

        OSS client = new OSSClientBuilder().build(endPoint, accessKey, secretKey, config);
        log.info("阿里云OSS客户端初始化成功: endpoint={}, connectionTimeout=30s, socketTimeout=120s, requestTimeout=300s, maxErrorRetry=3", endPoint);
        return client;
    }
}
