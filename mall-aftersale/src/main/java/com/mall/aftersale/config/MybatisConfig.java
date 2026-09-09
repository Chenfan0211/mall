package com.mall.aftersale.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.OutboxEventMapper;
import com.mall.common.event.OutboxPublisher;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;

@Configuration
@MapperScan({"com.mall.aftersale.mapper", "com.mall.common.event"})
public class MybatisConfig {

    @Bean
    public OutboxPublisher outboxPublisher(final OutboxEventMapper mapper, final ObjectMapper objectMapper,
            @Value("${spring.application.name}") final String serviceName) {
        return new OutboxPublisher(serviceName, mapper, event -> {
            throw new IllegalStateException("Outbox writer does not publish directly");
        }, objectMapper);
    }
}
