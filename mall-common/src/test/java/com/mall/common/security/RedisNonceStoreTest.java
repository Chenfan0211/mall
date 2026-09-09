package com.mall.common.security;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

class RedisNonceStoreTest {
    @Test
    void claimUsesSetIfAbsentWithTtl() {
        final StringRedisTemplate redis = org.mockito.Mockito.mock(StringRedisTemplate.class);
        final ValueOperations<String, String> values = org.mockito.Mockito.mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(eq("mall:security:relay:nonce:svc:n1"), eq("1"), anyLong(), eq(TimeUnit.MILLISECONDS)))
                .thenReturn(true);

        assertTrue(new RedisNonceStore(redis).claim("svc:n1", Duration.ofMinutes(5)));
        verify(values).setIfAbsent("mall:security:relay:nonce:svc:n1", "1", 300000L, TimeUnit.MILLISECONDS);
    }
}
