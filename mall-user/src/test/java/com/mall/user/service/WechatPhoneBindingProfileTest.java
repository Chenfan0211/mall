package com.mall.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

class WechatPhoneBindingProfileTest {

    @Test
    void prodRegistersOnlyTheProductionPhoneBindingChannel() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles("prod");
            context.register(DisabledWechatPhoneBindingService.class, ProductionBindingStub.class);
            context.refresh();

            assertEquals(1, context.getBeansOfType(WechatPhoneBindingService.class).size());
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class ProductionBindingStub {

        @Bean
        WechatPhoneBindingService productionWechatPhoneBindingService() {
            return (userId, code) -> "13800000000";
        }
    }
}
