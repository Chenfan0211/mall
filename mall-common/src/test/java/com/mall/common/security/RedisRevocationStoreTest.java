package com.mall.common.security;

import static org.mockito.Mockito.verify;

import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

class RedisRevocationStoreTest {

    @Test
    void revoke_writesJtiWithTtl() {
        final StringRedisTemplate redis = Mockito.mock(StringRedisTemplate.class);
        final ValueOperations<String, String> values = Mockito.mock(ValueOperations.class);
        Mockito.when(redis.opsForValue()).thenReturn(values);
        final RedisRevocationStore store = new RedisRevocationStore(redis);

        store.revoke("jti-1", 120L);

        verify(values).set("mall:auth:revoked:jti-1", "1", 120L, TimeUnit.SECONDS);
    }
}
