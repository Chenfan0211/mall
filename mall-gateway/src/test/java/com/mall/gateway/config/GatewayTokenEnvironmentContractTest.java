package com.mall.gateway.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.security.InMemoryRevocationStore;
import com.mall.common.security.LoginTokenCodec;
import com.mall.common.security.LoginTokenDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;

class GatewayTokenEnvironmentContractTest {

    private static final String ACCESS_SECRET = "sandbox-access-secret-at-least-32-characters";
    private static final String REFRESH_SECRET = "sandbox-refresh-secret-at-least-32-characters";

    @Test
    void gatewayDecodesTokenIssuedForTheConfiguredSandboxEnvironment() {
        final ObjectMapper objectMapper = new ObjectMapper();
        final InMemoryRevocationStore revocationStore = new InMemoryRevocationStore();
        final LoginTokenCodec authCodec = new LoginTokenCodec(objectMapper, ACCESS_SECRET, REFRESH_SECRET,
                revocationStore, "mall-sandbox", "SANDBOX", "mall:sandbox:session:");
        final LoginTokenCodec gatewayCodec = new GatewayTokenConfig().loginTokenCodec(objectMapper,
                ACCESS_SECRET, REFRESH_SECRET, "sandbox", revocationStore,
                "mall-sandbox", "SANDBOX", "mall:sandbox:session:");

        final LoginTokenDTO login = new LoginTokenDTO();
        login.setAccountId(101L);
        login.setSubjectType(6L);
        login.setSubjectId(1001L);
        login.setPortalCode("user-h5");
        final String accessToken = authCodec.encode(login, "access", 1800L);

        assertEquals(101L, gatewayCodec.decode(accessToken, "access").getAccountId());
    }

    @Test
    void gatewayDecodesTokenIssuedForTheConfiguredProductionEnvironment() {
        final ObjectMapper objectMapper = new ObjectMapper();
        final InMemoryRevocationStore revocationStore = new InMemoryRevocationStore();
        final String prodAccessSecret = "prod-access-secret-isolated-at-least-32-chars";
        final String prodRefreshSecret = "prod-refresh-secret-isolated-at-least-32-chars";
        final LoginTokenCodec authCodec = new LoginTokenCodec(objectMapper, prodAccessSecret, prodRefreshSecret,
                revocationStore, "mall-production", "PROD", "mall:prod:session:");
        final LoginTokenCodec gatewayCodec = new GatewayTokenConfig().loginTokenCodec(objectMapper,
                prodAccessSecret, prodRefreshSecret, "prod", revocationStore,
                "mall-production", "PROD", "mall:prod:session:");

        final LoginTokenDTO login = new LoginTokenDTO();
        login.setAccountId(201L);
        login.setSubjectType(6L);
        login.setSubjectId(2001L);
        login.setPortalCode("user-h5");
        final String accessToken = authCodec.encode(login, "access", 1800L);

        final LoginTokenDTO decoded = gatewayCodec.decode(accessToken, "access");
        assertEquals(201L, decoded.getAccountId());
        assertEquals(2001L, decoded.getSubjectId());
        assertEquals("PROD", decoded.getEnvironmentMode());
    }

    @Test
    void gatewayRejectsTokenIssuedForAnotherEnvironment() {
        final ObjectMapper objectMapper = new ObjectMapper();
        final InMemoryRevocationStore revocationStore = new InMemoryRevocationStore();
        final LoginTokenCodec prodCodec = new LoginTokenCodec(objectMapper, ACCESS_SECRET, REFRESH_SECRET,
                revocationStore, "mall-production", "PROD", "mall:prod:session:");
        final LoginTokenCodec sandboxGatewayCodec = new GatewayTokenConfig().loginTokenCodec(objectMapper,
                ACCESS_SECRET, REFRESH_SECRET, "sandbox", revocationStore,
                "mall-sandbox", "SANDBOX", "mall:sandbox:session:");

        final LoginTokenDTO login = new LoginTokenDTO();
        login.setAccountId(101L);
        login.setSubjectType(6L);
        login.setSubjectId(1001L);
        login.setPortalCode("user-h5");

        assertNull(sandboxGatewayCodec.decode(prodCodec.encode(login, "access", 1800L), "access"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void sandboxGatewayRejectsMissingRedisRevocationStore() {
        final ObjectProvider<StringRedisTemplate> provider = org.mockito.Mockito.mock(ObjectProvider.class);
        org.mockito.Mockito.when(provider.getIfAvailable()).thenReturn(null);

        assertThrows(IllegalStateException.class,
                () -> new GatewayTokenConfig().revocationStore(provider, "sandbox"));
    }
}
