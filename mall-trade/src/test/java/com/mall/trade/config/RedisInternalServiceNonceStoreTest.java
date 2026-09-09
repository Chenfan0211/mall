package com.mall.trade.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class RedisInternalServiceNonceStoreTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Test
    void claim_usesAtomicSetIfAbsentWithTtl() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent("mall:internal-auth:nonce:mall-user:nonce-1",
                "1", Duration.ofMinutes(5))).thenReturn(true, false);
        final RedisInternalServiceNonceStore store = new RedisInternalServiceNonceStore(redisTemplate);

        assertTrue(store.claim("mall-user:nonce-1", Duration.ofMinutes(5)));
        assertFalse(store.claim("mall-user:nonce-1", Duration.ofMinutes(5)));

        verify(valueOperations, org.mockito.Mockito.times(2)).setIfAbsent(
                "mall:internal-auth:nonce:mall-user:nonce-1", "1", Duration.ofMinutes(5));
    }
}
