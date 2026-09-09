package com.mall.common.security;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.data.redis.core.StringRedisTemplate;

/** Installs the process-wide nonce store used by manually-created security filters. */
@Configuration
public class RelayNonceStoreConfiguration {
    public RelayNonceStoreConfiguration(final ObjectProvider<StringRedisTemplate> redisProvider,
            final Environment environment,
            @org.springframework.beans.factory.annotation.Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}")
            final String relaySecret) {
        final StringRedisTemplate redis = redisProvider.getIfAvailable();
        RuntimeProfileSafety.requireSingleRuntimeProfile(environment);
        if (environment.acceptsProfiles(Profiles.of("prod", "sandbox"))) {
            if (relaySecret == null || relaySecret.isBlank()) {
                throw new IllegalStateException("生产或 Sandbox 环境必须配置内部 Relay 签名密钥");
            }
            if (redis == null || redis.getConnectionFactory() == null) {
                throw new IllegalStateException("生产或 Sandbox 环境 Relay nonce 必须使用 Redis");
            }
            try (org.springframework.data.redis.connection.RedisConnection connection =
                    redis.getConnectionFactory().getConnection()) {
                if (!"PONG".equalsIgnoreCase(connection.ping())) {
                    throw new IllegalStateException("生产或 Sandbox 环境 Relay nonce Redis 不可用");
                }
            } catch (RuntimeException ex) {
                throw new IllegalStateException("生产或 Sandbox 环境 Relay nonce Redis 不可用", ex);
            }
            GatewayAuthenticationFilter.configureNonceStore(new RedisNonceStore(redis));
        } else if (redis != null) {
            GatewayAuthenticationFilter.configureNonceStore(new RedisNonceStore(redis));
        }
    }
}
