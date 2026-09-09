package com.mall.user.config;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.util.StringUtils;

@Configuration
public class MinioStorageConfig {

    @Bean("minioInternalClient")
    public MinioClient minioInternalClient(
            @Value("${mall.storage.minio.endpoint:}") final String endpoint,
            @Value("${mall.storage.minio.access-key:}") final String accessKey,
            @Value("${mall.storage.minio.secret-key:}") final String secretKey) {
        return buildClient(endpoint, accessKey, secretKey);
    }

    @Bean("minioPublicClient")
    public MinioClient minioPublicClient(
            @Value("${mall.storage.minio.public-endpoint:}") final String endpoint,
            @Value("${mall.storage.minio.access-key:}") final String accessKey,
            @Value("${mall.storage.minio.secret-key:}") final String secretKey) {
        return buildClient(endpoint, accessKey, secretKey);
    }

    private MinioClient buildClient(final String endpoint, final String accessKey, final String secretKey) {
        if (!StringUtils.hasText(endpoint) || !StringUtils.hasText(accessKey) || !StringUtils.hasText(secretKey)) {
            throw new IllegalStateException("MinIO endpoint and credentials must be configured");
        }
        return MinioClient.builder().endpoint(endpoint.trim())
                .credentials(accessKey.trim(), secretKey.trim()).build();
    }
}
