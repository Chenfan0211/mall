package com.mall.gateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.security.LoginTokenCodec;
import com.mall.common.security.InMemoryRevocationStore;
import com.mall.common.security.RedisRevocationStore;
import com.mall.common.security.RevocationStore;
import com.mall.common.security.RuntimeProfileSafety;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
public class GatewayTokenConfig {

    @Bean
    public LoginTokenCodec loginTokenCodec(
            final ObjectMapper objectMapper,
            @Value("${mall.security.access-token-secret:${mall.security.token-secret}}") final String accessTokenSecret,
            @Value("${mall.security.refresh-token-secret:${mall.security.token-secret}}") final String refreshTokenSecret,
            @Value("${spring.profiles.active:}") final String activeProfiles,
            final RevocationStore revocationStore,
            @Value("${mall.security.token-issuer:mall-production}") final String tokenIssuer,
            @Value("${mall.security.environment-mode:PROD}") final String environmentMode,
            @Value("${mall.security.session-prefix:prod:}") final String sessionPrefix) {
        if (protectedProfile(activeProfiles) && accessTokenSecret.equals(refreshTokenSecret)) {
            throw new IllegalStateException("生产环境必须使用相互独立的 Access/Refresh Token 密钥");
        }
        return new LoginTokenCodec(objectMapper, accessTokenSecret, refreshTokenSecret, revocationStore,
                tokenIssuer, environmentMode, sessionPrefix);
    }

    @Bean
    public RevocationStore revocationStore(final ObjectProvider<StringRedisTemplate> redisTemplateProvider,
            @Value("${spring.profiles.active:}") final String activeProfiles) {
        final StringRedisTemplate template = redisTemplateProvider.getIfAvailable();
        if (template == null) {
            if (protectedProfile(activeProfiles)) {
                throw new IllegalStateException("生产或 Sandbox 网关必须配置 Redis，禁止使用内存令牌撤销存储");
            }
            return new InMemoryRevocationStore();
        }
        if (protectedProfile(activeProfiles) && template.getConnectionFactory() == null) {
            throw new IllegalStateException("生产或 Sandbox 网关 Redis 连接工厂未配置");
        }
        if (protectedProfile(activeProfiles)) {
            try (org.springframework.data.redis.connection.RedisConnection connection =
                    template.getConnectionFactory().getConnection()) {
                if (!"PONG".equalsIgnoreCase(connection.ping())) {
                    throw new IllegalStateException("生产或 Sandbox 网关 Redis 会话存储不可用");
                }
            } catch (RuntimeException exception) {
                throw new IllegalStateException("生产或 Sandbox 网关 Redis 会话存储不可用", exception);
            }
        }
        return new RedisRevocationStore(template);
    }

    @Bean
    public Object relaySignatureProductionGuard(
            @Value("${spring.profiles.active:}") final String activeProfiles,
            @Value("${mall.security.internal-relay-secret:}") final String relaySecret) {
        if (protectedProfile(activeProfiles) && (relaySecret == null || relaySecret.isBlank())) {
            throw new IllegalStateException("生产或 Sandbox 网关必须配置下游身份转发签名密钥");
        }
        return new Object();
    }

    @Bean
    public Object runtimeProfileSafetyGuard(final org.springframework.core.env.Environment environment) {
        RuntimeProfileSafety.requireSingleRuntimeProfile(environment);
        return new Object();
    }

    @Bean
    public Object corsProductionGuard(
            @Value("${spring.profiles.active:}") final String activeProfiles,
            @Value("${MALL_CORS_ALLOWED_ORIGINS:}") final String corsOrigins) {
        if (activeProfiles.contains("prod")) {
            validateProductionCors(corsOrigins);
        }
        return new Object();
    }

    static void validateProductionCors(final String origins) {
        if (origins == null || origins.isBlank()) {
            throw new IllegalStateException("生产网关必须配置 CORS 来源白名单");
        }
        for (final String origin : origins.split(",")) {
            final String value = origin.trim().toLowerCase(java.util.Locale.ROOT);
            if (value.isBlank() || "*".equals(value) || "null".equals(value)
                    || value.contains("localhost") || value.contains("127.0.0.1")
                    || !value.startsWith("https://")) {
                throw new IllegalStateException("生产 CORS 仅允许明确的 HTTPS 来源: " + origin);
            }
        }
    }

    private static boolean protectedProfile(final String activeProfiles) {
        return java.util.Arrays.stream((activeProfiles == null ? "" : activeProfiles).split(","))
                .map(String::trim)
                .anyMatch(profile -> "prod".equals(profile) || "sandbox".equals(profile));
    }
}
