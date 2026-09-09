package com.mall.wms.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.common.event.OutboxEventMapper;
import com.mall.common.event.OutboxPublisher;
import java.time.LocalDateTime;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** WMS events must be durably outboxed and published through a real RocketMQ transport. */
@Configuration
@EnableScheduling
public class WmsEventRuntimeConfiguration {

    @Bean
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @ConditionalOnMissingBean(OutboxPublisher.class)
    public OutboxPublisher wmsOutboxPublisher(final OutboxEventMapper mapper,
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

    /** Local tests may use an in-memory transport; it is never registered in production. */
    @Bean
    @Profile("test")
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "false", matchIfMissing = true)
    @ConditionalOnMissingBean(OutboxPublisher.class)
    public OutboxPublisher wmsTestOutboxPublisher(final OutboxEventMapper mapper, final ObjectMapper objectMapper) {
        return new OutboxPublisher("mall-wms-test", mapper, event -> { }, objectMapper, EventRuntimeMetrics.noop());
    }

    @Bean
    public Object wmsProductionEventGuard(
            @Value("${spring.profiles.active:}") final String activeProfiles,
            @Value("${mall.event.rocketmq.enabled:false}") final boolean enabled) {
        if (activeProfiles.contains("prod") && !enabled) {
            throw new IllegalStateException("生产 WMS 必须启用 RocketMQ，禁止使用占位 Outbox transport");
        }
        return new Object();
    }

    @Bean
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    public WmsOutboxPublishJob wmsOutboxPublishJob(final OutboxPublisher publisher) {
        return new WmsOutboxPublishJob(publisher);
    }

    public static final class WmsOutboxPublishJob {
        private final OutboxPublisher publisher;

        public WmsOutboxPublishJob(final OutboxPublisher publisher) {
            this.publisher = publisher;
        }

        @Scheduled(fixedDelayString = "${mall.event.rocketmq.publish-interval-ms:1000}")
        public void publish() {
            publisher.publishPending(LocalDateTime.now(), 100);
        }
    }
}
