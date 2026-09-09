package com.mall.supplier.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.common.event.OutboxEventMapper;
import com.mall.common.event.OutboxPublisher;
import java.time.LocalDateTime;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;

/** Supplier write commands require a durable Outbox and a real RocketMQ transport in production. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
public class SupplierEventRuntimeConfiguration {

    @Bean
    public OutboxPublisher supplierOutboxPublisher(final OutboxEventMapper mapper,
            final RocketMQTemplate rocketMQTemplate,
            @Value("${mall.event.rocketmq.topic-prefix:MALL_}") final String topicPrefix,
            @Value("${spring.application.name}") final String serviceName) {
        return new OutboxPublisher(serviceName, mapper, event -> {
            final Message<EventEnvelope> message = MessageBuilder.withPayload(event)
                    .setHeader("KEYS", event.getBizKey())
                    .setHeader("MESSAGE_ID", event.getMsgId())
                    .build();
            rocketMQTemplate.syncSend(topicPrefix + event.getEventType(), message);
        }, new ObjectMapper().findAndRegisterModules(), EventRuntimeMetrics.noop());
    }

    @Bean
    public SupplierOutboxPublishJob supplierOutboxPublishJob(final OutboxPublisher publisher) {
        return new SupplierOutboxPublishJob(publisher);
    }

    public static final class SupplierOutboxPublishJob {
        private final OutboxPublisher publisher;

        public SupplierOutboxPublishJob(final OutboxPublisher publisher) {
            this.publisher = publisher;
        }

        @Scheduled(fixedDelayString = "${mall.event.rocketmq.publish-interval-ms:1000}")
        public void publish() {
            publisher.publishPending(LocalDateTime.now(), 100);
        }
    }
}
