package com.mall.common.security;

import java.util.concurrent.TimeUnit;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.StringRedisTemplate;

public class RedisRevocationStore implements RevocationStore {

    private static final String KEY_PREFIX = "mall:auth:revoked:";
    private static final String SESSION_PREFIX = "mall:auth:session:";
    private static final DefaultRedisScript<Long> ROTATE_SCRIPT = new DefaultRedisScript<>(
            "local current = redis.call('GET', KEYS[1]); "
                    + "if current ~= ARGV[1] then return 0 end; "
                    + "redis.call('SET', KEYS[1], ARGV[2], 'EX', ARGV[3]); return 1",
            Long.class);
    private final StringRedisTemplate redisTemplate;

    public RedisRevocationStore(final StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void revoke(final String jti, final long ttlSeconds) {
        if (jti != null && !jti.isBlank() && ttlSeconds > 0) {
            redisTemplate.opsForValue().set(KEY_PREFIX + jti, "1", ttlSeconds, TimeUnit.SECONDS);
        }
    }

    @Override
    public boolean isRevoked(final String jti) {
        return jti != null && Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + jti));
    }

    @Override
    public void registerSession(final String sessionId, final String refreshJti, final long ttlSeconds) {
        if (sessionId != null && refreshJti != null && ttlSeconds > 0) {
            redisTemplate.opsForValue().set(SESSION_PREFIX + sessionId, refreshJti, ttlSeconds, TimeUnit.SECONDS);
        }
    }

    @Override
    public boolean isSessionActive(final String sessionId, final String refreshJti) {
        return sessionId != null && refreshJti != null
                && refreshJti.equals(redisTemplate.opsForValue().get(SESSION_PREFIX + sessionId));
    }

    @Override
    public boolean rotateSession(final String sessionId, final String oldRefreshJti,
            final String newRefreshJti, final long ttlSeconds) {
        if (sessionId == null || oldRefreshJti == null || newRefreshJti == null || ttlSeconds <= 0) {
            return false;
        }
        final Long result = redisTemplate.execute(ROTATE_SCRIPT,
                java.util.List.of(SESSION_PREFIX + sessionId), oldRefreshJti, newRefreshJti,
                String.valueOf(ttlSeconds));
        return Long.valueOf(1L).equals(result);
    }

    @Override
    public void revokeSession(final String sessionId, final long ttlSeconds) {
        if (sessionId != null) {
            redisTemplate.delete(SESSION_PREFIX + sessionId);
        }
    }
}
