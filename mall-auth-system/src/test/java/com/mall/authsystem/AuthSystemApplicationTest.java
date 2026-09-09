package com.mall.authsystem;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.security.RevocationStore;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.GatewayAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.env.MockEnvironment;

class AuthSystemApplicationTest {

    @Test
    void sandboxRejectsSharedAccessAndRefreshTokenSecret() {
        final MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("sandbox");

        assertThrows(IllegalStateException.class,
                () -> new AuthSystemApplication().loginTokenCodec(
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
    void sandboxRejectsMissingRedisRevocationStore() {
        final ObjectProvider<StringRedisTemplate> provider = org.mockito.Mockito.mock(ObjectProvider.class);
        org.mockito.Mockito.when(provider.getIfAvailable()).thenReturn(null);
        final MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("sandbox");

        assertThrows(IllegalStateException.class,
                () -> new AuthSystemApplication().revocationStore(provider, environment));
    }

    @Test
    void securityFilterUsesSpringSandboxProfileWithoutJvmProfileProperty() throws Exception {
        final String previous = System.getProperty("spring.profiles.active");
        try {
            System.clearProperty("spring.profiles.active");
            final MockEnvironment environment = new MockEnvironment();
            environment.setActiveProfiles("sandbox");
            environment.setProperty("mall.security.internal-relay-secret", "relay-secret");
            final GatewayAuthenticationFilter filter =
                    new AuthSystemApplication().gatewayAuthenticationFilter(environment);
            final org.springframework.mock.web.MockHttpServletRequest request =
                    new org.springframework.mock.web.MockHttpServletRequest("GET", "/api/auth/accounts");
            request.addHeader(AuthHeaderNames.ACCOUNT_ID, "700001");
            final org.springframework.mock.web.MockHttpServletResponse response =
                    new org.springframework.mock.web.MockHttpServletResponse();

            filter.doFilter(request, response, (req, res) -> {
                throw new AssertionError("unsigned request must not reach auth-system");
            });

            org.junit.jupiter.api.Assertions.assertEquals(HttpServletResponse.SC_UNAUTHORIZED, response.getStatus());
        } finally {
            if (previous == null) {
                System.clearProperty("spring.profiles.active");
            } else {
                System.setProperty("spring.profiles.active", previous);
            }
        }
    }
}
