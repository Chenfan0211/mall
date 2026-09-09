package com.mall.settlement;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;

class SettlementRuntimeGuardTest {

    private final SettlementApplication application = new SettlementApplication();

    @Test
    void productionRequiresRocketMqButMayStartWithPaymentsClosed() {
        assertThrows(IllegalStateException.class,
                () -> application.settlementProductionRuntimeGuard("prod", false, true));
        assertDoesNotThrow(
                () -> application.settlementProductionRuntimeGuard("prod", true, false));
    }

    @Test
    void nonProductionMayUseDisabledDependenciesForLocalTests() {
        assertDoesNotThrow(() -> application.settlementProductionRuntimeGuard("test", false, false));
    }

    @Test
    void sandboxProfileUsesIsolatedRocketMqTopicsAndConsumerGroups() throws IOException {
        final var sources = new YamlPropertySourceLoader().load("sandbox",
                new ClassPathResource("application-sandbox.yml"));
        final var source = sources.get(0);

        org.junit.jupiter.api.Assertions.assertEquals("MALL_SANDBOX_",
                source.getProperty("mall.event.rocketmq.topic-prefix"));
        org.junit.jupiter.api.Assertions.assertEquals("mall_sandbox_payment_group",
                source.getProperty("mall.event.rocketmq.payment-consumer-group"));
        org.junit.jupiter.api.Assertions.assertEquals("mall_sandbox_settlement_group",
                source.getProperty("mall.event.rocketmq.consumer-group"));
        org.junit.jupiter.api.Assertions.assertEquals(Boolean.FALSE,
                source.getProperty("payment.wechat.enabled"));
    }
}
