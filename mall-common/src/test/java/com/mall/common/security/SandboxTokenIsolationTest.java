package com.mall.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class SandboxTokenIsolationTest {

    @Test
    void sandboxTokenCarriesEnvironmentAndCannotBeDecodedByProductionCodec() {
        final ObjectMapper mapper = new ObjectMapper();
        final LoginTokenCodec sandbox = new LoginTokenCodec(mapper,
                "sandbox-access-secret-32-characters", "sandbox-refresh-secret-32-characters",
                new InMemoryRevocationStore(), "mall-sandbox", "SANDBOX", "sandbox:");
        final LoginTokenCodec production = new LoginTokenCodec(mapper,
                "production-access-secret-32-char", "production-refresh-secret-32-char",
                new InMemoryRevocationStore(), "mall-production", "PROD", "prod:");
        final LoginTokenDTO login = new LoginTokenDTO();
        login.setAccountId(740010L);

        final String token = sandbox.encode(login, "access", 300L);
        final LoginTokenDTO decoded = sandbox.decode(token, "access");

        assertEquals("SANDBOX", decoded.getEnvironmentMode());
        assertTrue(sandbox.newSessionId().startsWith("sandbox:"));
        assertNull(production.decode(token, "access"));
    }
}
