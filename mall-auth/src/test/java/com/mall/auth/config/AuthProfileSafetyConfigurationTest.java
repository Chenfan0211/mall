package com.mall.auth.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.auth.entity.WechatIdentity;
import com.mall.auth.integration.WechatCode2SessionClient;
import com.mall.auth.service.AuthService;
import com.mall.auth.service.DisabledWechatLoginService;
import com.mall.auth.service.WechatLoginService;
import com.mall.auth.service.impl.SandboxWechatLoginService;
import com.mall.auth.service.impl.WechatLoginServiceImpl;
import com.mall.system.service.AccountService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

class AuthProfileSafetyConfigurationTest {

    @Test
    void eachSupportedProfileRegistersExactlyOneWechatLoginService() {
        try (AnnotationConfigApplicationContext sandbox = context("sandbox");
                AnnotationConfigApplicationContext prod = context("prod")) {
            assertEquals(1, sandbox.getBeansOfType(WechatLoginService.class).size());
            assertInstanceOf(SandboxWechatLoginService.class, sandbox.getBean(WechatLoginService.class));
            assertEquals(1, prod.getBeansOfType(WechatLoginService.class).size());
            assertInstanceOf(WechatLoginServiceImpl.class, prod.getBean(WechatLoginService.class));
        }
    }

    @Test
    void prodAndSandboxProfilesFailDuringContextStartup() {
        assertThrows(RuntimeException.class, () -> {
            try (AnnotationConfigApplicationContext ignored = context("prod", "sandbox")) {
                // context creation must fail before a login service can be selected
            }
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"test,prod", "test,sandbox", "test,prod,sandbox"})
    void anyCombinationOfTestSandboxAndProdProfilesFailsDuringContextStartup(final String profiles) {
        assertThrows(RuntimeException.class, () -> {
            try (AnnotationConfigApplicationContext ignored = context(profiles.split(","))) {
                // mutually exclusive runtime profiles must fail before login services are selected
            }
        });
    }

    private AnnotationConfigApplicationContext context(final String... profiles) {
        final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.getEnvironment().setActiveProfiles(profiles);
        context.register(WechatLoginServicesConfiguration.class);
        context.refresh();
        return context;
    }

    @Configuration
    @Import({DisabledWechatLoginService.class, SandboxWechatLoginService.class,
            WechatLoginServiceImpl.class, AuthProfileSafetyConfiguration.class})
    static class WechatLoginServicesConfiguration {
        @Bean
        WechatCode2SessionClient code2SessionClient() { return org.mockito.Mockito.mock(WechatCode2SessionClient.class); }
        @Bean
        @SuppressWarnings("unchecked")
        BaseMapper<WechatIdentity> identityMapper() { return org.mockito.Mockito.mock(BaseMapper.class); }
        @Bean
        AccountService accountService() { return org.mockito.Mockito.mock(AccountService.class); }
        @Bean
        AuthService authService() { return org.mockito.Mockito.mock(AuthService.class); }
        @Bean
        WechatLoginConfig.Properties wechatProperties() {
            final WechatLoginConfig.Properties properties = new WechatLoginConfig.Properties();
            properties.setAppId("wx-prod");
            properties.setAppSecret("wx-prod-secret");
            return properties;
        }
        @Bean
        SandboxWechatLoginProperties sandboxWechatLoginProperties() {
            final SandboxWechatLoginProperties properties = new SandboxWechatLoginProperties();
            properties.setAliases(Map.of("buyer-a", "ACC_TEST_USER_H5"));
            return properties;
        }
    }
}
