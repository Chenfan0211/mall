package com.mall.common.security;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.env.MockEnvironment;

class RelayNonceStoreConfigurationTest {

    @Test
    void sandboxRequiresRelaySecretAndRedisNonceStore() {
        @SuppressWarnings("unchecked")
        final ObjectProvider<StringRedisTemplate> noRedis = mock(ObjectProvider.class);
        when(noRedis.getIfAvailable()).thenReturn(null);

        assertThrows(IllegalStateException.class,
                () -> new RelayNonceStoreConfiguration(noRedis, sandboxEnvironment(), ""));
        assertThrows(IllegalStateException.class,
                () -> new RelayNonceStoreConfiguration(noRedis, sandboxEnvironment(), "relay-secret"));
    }

    @Test
    void sandboxRejectsUnavailableRedisDuringStartupPing() {
        @SuppressWarnings("unchecked")
        final ObjectProvider<StringRedisTemplate> redisProvider = mock(ObjectProvider.class);
        final StringRedisTemplate redis = mock(StringRedisTemplate.class);
        final org.springframework.data.redis.connection.RedisConnectionFactory connectionFactory =
                mock(org.springframework.data.redis.connection.RedisConnectionFactory.class);
        final org.springframework.data.redis.connection.RedisConnection connection =
                mock(org.springframework.data.redis.connection.RedisConnection.class);
        when(redisProvider.getIfAvailable()).thenReturn(redis);
        when(redis.getConnectionFactory()).thenReturn(connectionFactory);
        when(connectionFactory.getConnection()).thenReturn(connection);
        when(connection.ping()).thenReturn("NOPE");

        assertThrows(IllegalStateException.class,
                () -> new RelayNonceStoreConfiguration(redisProvider, sandboxEnvironment(), "relay-secret"));
    }

    private MockEnvironment sandboxEnvironment() {
        final MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("sandbox");
        return environment;
    }
}
