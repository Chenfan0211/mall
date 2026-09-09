package com.mall.aftersale.config;

import com.mall.common.security.InternalServiceNonceStore;
import java.time.Duration;
import org.springframework.data.redis.core.StringRedisTemplate;

public final class RedisInternalServiceNonceStore implements InternalServiceNonceStore {

    private static final String KEY_PREFIX = "mall:internal-auth:nonce:";
    private final StringRedisTemplate redisTemplate;

    public RedisInternalServiceNonceStore(final StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean claim(final String key, final Duration ttl) {
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(KEY_PREFIX + key, "1", ttl));
    }
}
