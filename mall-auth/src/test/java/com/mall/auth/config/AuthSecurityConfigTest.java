package com.mall.auth.config;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.security.RevocationStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.env.MockEnvironment;

class AuthSecurityConfigTest {

    @Test
    void sandboxAuthRejectsSharedAccessAndRefreshTokenSecret() {
        final MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("sandbox");

        assertThrows(IllegalStateException.class,
                () -> new AuthSecurityConfig().loginTokenCodec(
                        new ObjectMapper(),
                        "sandbox-shared-token-secret-32-characters",
                        "sandbox-shared-token-secret-32-characters",
                        "mall-sandbox",
                        "SANDBOX",
                        "sandbox:",
                        environment,
                        org.mockito.Mockito.mock(RevocationStore.class)));
    }

    @Test
    @SuppressWarnings("unchecked")
    void sandboxAuthRejectsMissingRedisRevocationStore() {
        final ObjectProvider<StringRedisTemplate> provider = org.mockito.Mockito.mock(ObjectProvider.class);
        org.mockito.Mockito.when(provider.getIfAvailable()).thenReturn(null);
        final MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("sandbox");

        assertThrows(IllegalStateException.class,
                () -> new AuthSecurityConfig().revocationStore(provider, environment));
    }
}
