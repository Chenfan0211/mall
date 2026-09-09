package com.mall.common.security;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.springframework.data.redis.core.StringRedisTemplate;

/** Redis-backed nonce claim used by relay authentication. Fails closed on Redis errors. */
public final class RedisNonceStore implements InternalServiceNonceStore {
    private static final String PREFIX = "mall:security:relay:nonce:";
    private final StringRedisTemplate redisTemplate;

    public RedisNonceStore(final StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean claim(final String key, final Duration ttl) {
        if (key == null || key.isBlank() || ttl == null || ttl.isNegative() || ttl.isZero()) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(
                    PREFIX + key, "1", ttl.toMillis(), TimeUnit.MILLISECONDS));
        } catch (RuntimeException ex) {
            return false;
        }
    }
}
