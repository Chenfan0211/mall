package com.mall.gateway.config;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import org.junit.jupiter.api.Test;

class GatewayCorsConfigTest {

    @Test
    void productionCorsRejectsWildcardAndLocalOrigins() {
        assertThrows(IllegalStateException.class,
                () -> GatewayTokenConfig.validateProductionCors("*"));
        assertThrows(IllegalStateException.class,
                () -> GatewayTokenConfig.validateProductionCors("http://localhost:5173"));
        assertThrows(IllegalStateException.class,
                () -> GatewayTokenConfig.validateProductionCors("http://mall.example.com"));
    }

    @Test
    void productionCorsAcceptsExplicitHttpsOrigins() {
        assertDoesNotThrow(() -> GatewayTokenConfig.validateProductionCors(
                "https://h5.example.com,https://admin.example.com"));
    }
}
