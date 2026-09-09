package com.mall.supplier.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Production must fail fast when the durable event transport is disabled. */
@Configuration
public class SupplierProductionEventGuardConfiguration {

    @Bean
    public Object supplierProductionEventGuard(
            @Value("${spring.profiles.active:}") final String activeProfiles,
            @Value("${mall.event.rocketmq.enabled:false}") final boolean enabled) {
        if (activeProfiles.contains("prod") && !enabled) {
            throw new IllegalStateException("生产供应商服务必须启用 RocketMQ，禁止静默丢失 Outbox 事件");
        }
        return new Object();
    }
}
