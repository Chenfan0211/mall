package com.mall.operation.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.OutboxEventMapper;
import com.mall.common.event.OutboxPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;

@Configuration
public class OutboxConfig {

    @Bean
    public OutboxPublisher outboxPublisher(final OutboxEventMapper mapper, final ObjectMapper objectMapper,
            @Value("${spring.application.name}") final String serviceName) {
        return new OutboxPublisher(serviceName, mapper, event -> {
            throw new IllegalStateException("Outbox 写入方不允许跳过发布任务直接投递");
        }, objectMapper);
    }
}
