package com.mall.sale.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.common.event.OutboxEventMapper;
import com.mall.common.event.OutboxPublisher;
import java.time.LocalDateTime;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Sale cutoff commands require a durable Outbox and RocketMQ transport. */
@Configuration
@EnableScheduling
@MapperScan("com.mall.common.event")
public class SaleEventRuntimeConfiguration {

    @Bean
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @ConditionalOnMissingBean(OutboxPublisher.class)
    public OutboxPublisher saleOutboxPublisher(final OutboxEventMapper mapper,
            final RocketMQTemplate rocketMQTemplate,
            @Value("${mall.event.rocketmq.topic-prefix:MALL_}") final String topicPrefix,
            final ObjectMapper objectMapper,
            @Value("${spring.application.name}") final String serviceName) {
        return new OutboxPublisher(serviceName, mapper, event -> {
            final Message<EventEnvelope> message = MessageBuilder.withPayload(event)
                    .setHeader("KEYS", event.getBizKey())
                    .setHeader("MESSAGE_ID", event.getMsgId())
                    .build();
            rocketMQTemplate.syncSend(topicPrefix + event.getEventType(), message);
        }, objectMapper, EventRuntimeMetrics.noop());
    }

    @Bean
    @Profile("test")
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "false", matchIfMissing = true)
    @ConditionalOnMissingBean(OutboxPublisher.class)
    public OutboxPublisher saleTestOutboxPublisher(final OutboxEventMapper mapper,
            final ObjectMapper objectMapper) {
        return new OutboxPublisher("mall-sale-test", mapper, event -> { }, objectMapper, EventRuntimeMetrics.noop());
    }

    @Bean
    public Object saleProductionEventGuard(
            @Value("${spring.profiles.active:}") final String activeProfiles,
            @Value("${mall.event.rocketmq.enabled:false}") final boolean enabled) {
        if (activeProfiles.contains("prod") && !enabled) {
            throw new IllegalStateException("生产 Sale 必须启用 RocketMQ，禁止截团事件静默丢失");
        }
        return new Object();
    }

    @Bean
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    public SaleOutboxPublishJob saleOutboxPublishJob(final OutboxPublisher publisher) {
        return new SaleOutboxPublishJob(publisher);
    }

    public static final class SaleOutboxPublishJob {
        private final OutboxPublisher publisher;
        public SaleOutboxPublishJob(final OutboxPublisher publisher) { this.publisher = publisher; }
        @Scheduled(fixedDelayString = "${mall.event.rocketmq.publish-interval-ms:1000}")
        public void publish() { publisher.publishPending(LocalDateTime.now(), 100); }
    }
}
