package com.mall.payment.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.mall.payment.mapper.PayTradeMapper;
import com.mall.payment.service.DisabledWechatPaymentGateway;
import com.mall.payment.service.SandboxWechatPaymentGateway;
import com.mall.payment.service.WechatPaymentGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class PaymentChannelSecurityConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withBean(PayTradeMapper.class, () -> mock(PayTradeMapper.class))
            .withUserConfiguration(PaymentChannelSecurityConfig.class, SandboxWechatPaymentGateway.class);

    @Test
    void productionRejectsTestCallbackMode() {
        assertThrows(IllegalStateException.class,
                () -> PaymentChannelSecurityConfig.validateProductionConfiguration("prod", true, true, true));
    }

    @Test
    void productionRequiresSignedCallbacksAndWechatChannel() {
        assertThrows(IllegalStateException.class,
                () -> PaymentChannelSecurityConfig.validateProductionConfiguration("prod", false, false, true));
        assertDoesNotThrow(
                () -> PaymentChannelSecurityConfig.validateProductionConfiguration("prod", false, true, false));
    }

    @Test
    void testProfileMayUseSimulation() {
        assertDoesNotThrow(() -> PaymentChannelSecurityConfig
                .validateProductionConfiguration("test", true, false, false));
    }

    @Test
    void sandboxRejectsRealWechatAndCannotRunTogetherWithProduction() {
        assertThrows(IllegalStateException.class,
                () -> PaymentChannelSecurityConfig.validateProductionConfiguration("sandbox", false, false, true));
        assertThrows(IllegalStateException.class,
                () -> PaymentChannelSecurityConfig.validateProductionConfiguration("prod,sandbox", false, true, false));
    }

    @ParameterizedTest
    @ValueSource(strings = {"test,prod", "test,sandbox", "test,prod,sandbox"})
    void anyCombinationOfTestSandboxAndProdProfilesIsRejected(final String profiles) {
        assertThrows(IllegalStateException.class,
                () -> PaymentChannelSecurityConfig.validateProductionConfiguration(profiles, false, true, false));
    }

    @ParameterizedTest
    @ValueSource(strings = {"test,prod", "test,sandbox", "test,prod,sandbox"})
    void anyCombinationOfTestSandboxAndProdProfilesFailsApplicationStartup(final String profiles) {
        contextRunner
                .withInitializer(context -> context.getEnvironment().setActiveProfiles(profiles.split(",")))
                .withPropertyValues(
                        "payment.callback.require-signature=true",
                        "payment.wechat.enabled=false")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void productionWithoutWechatCredentialsUsesExplicitlyDisabledGateway() {
        contextRunner
                .withInitializer(context -> context.getEnvironment().setActiveProfiles("prod"))
                .withPropertyValues(
                        "payment.callback.require-signature=true",
                        "payment.wechat.enabled=false")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(WechatPaymentGateway.class);
                    assertThat(context).getBean(WechatPaymentGateway.class)
                            .isInstanceOf(DisabledWechatPaymentGateway.class);
                    assertThat(context).doesNotHaveBean(SandboxWechatPaymentGateway.class);
                });
    }

    @Test
    void sandboxSelectsOnlySandboxWechatGateway() {
        contextRunner
                .withInitializer(context -> context.getEnvironment().setActiveProfiles("sandbox"))
                .withPropertyValues("payment.wechat.enabled=false")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(WechatPaymentGateway.class);
                    assertThat(context).getBean(WechatPaymentGateway.class)
                            .isInstanceOf(SandboxWechatPaymentGateway.class);
                    assertThat(context).doesNotHaveBean(DisabledWechatPaymentGateway.class);
                });
    }

    @Test
    void productionAndSandboxProfilesFailTheApplicationContext() {
        contextRunner
                .withInitializer(context -> context.getEnvironment().setActiveProfiles("prod", "sandbox"))
                .withPropertyValues(
                        "payment.callback.require-signature=true",
                        "payment.wechat.enabled=false")
                .run(context -> assertThat(context).hasFailed());
    }
}
