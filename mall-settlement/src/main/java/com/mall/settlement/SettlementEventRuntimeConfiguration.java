package com.mall.settlement;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.common.event.OutboxEventMapper;
import com.mall.common.event.OutboxPublisher;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Map;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** 聚合 Settlement 的 Outbox -> RocketMQ 运行时装配。生产开启 MQ 后不能再使用占位传输器。 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
public class SettlementEventRuntimeConfiguration {

    private static final Map<String, String> EVENT_TOPICS = Map.ofEntries(
            Map.entry("ORDER_CREATED", "ORDER_CREATED"),
            Map.entry("PAYMENT_SUCCESS", "PAYMENT_SUCCESS"),
            Map.entry("ORDER_PAY_TIMEOUT", "ORDER_PAY_TIMEOUT"),
            Map.entry("SALE_PERIOD_CLOSED", "SALE_PERIOD_CLOSED"),
            Map.entry("OUTBOUND_COMPLETED", "OUTBOUND_COMPLETED"),
            Map.entry("AFTERSALE_APPROVED", "AFTERSALE_APPROVED"),
            Map.entry("REFUND_SUCCESS", "REFUND_SUCCESS"),
            Map.entry("ORDER_COMPLETED", "ORDER_COMPLETED"),
            Map.entry("PURCHASE_CONFIRMED", "PURCHASE_CONFIRMED"),
            Map.entry("DELIVERY_SUBMITTED", "DELIVERY_SUBMITTED"),
            Map.entry("INBOUND_RECEIVED", "INBOUND_RECEIVED"),
            Map.entry("PURCHASE_SUPPLEMENTED", "PURCHASE_SUPPLEMENTED"),
            Map.entry("PURCHASE_SHORTAGE", "PURCHASE_SHORTAGE"),
            Map.entry("DELIVERY_CREATED", "DELIVERY_CREATED"),
            Map.entry("DELIVERY_ARRIVAL_PROOF", "DELIVERY_ARRIVAL_PROOF"));

    @Bean
    public EventRuntimeMetrics settlementEventRuntimeMetrics(final ObjectProvider<MeterRegistry> registryProvider) {
        final MeterRegistry registry = registryProvider.getIfAvailable();
        return registry == null ? EventRuntimeMetrics.noop() :
                new SettlementMicrometerEventRuntimeMetrics(registry);
    }

    @Bean
    public OutboxPublisher settlementOutboxPublisher(final OutboxEventMapper mapper,
            final RocketMQTemplate rocketMQTemplate,
            final ObjectMapper objectMapper,
            final EventRuntimeMetrics metrics,
            @Value("${mall.event.rocketmq.topic-prefix:MALL_}") final String topicPrefix,
            @Value("${spring.application.name}") final String serviceName) {
        final OutboxPublisher.EventTransport transport = event -> {
            final String suffix = EVENT_TOPICS.get(event.getEventType());
            if (suffix == null) {
                throw new IllegalArgumentException("未支持的 Settlement 事件类型: " + event.getEventType());
            }
            final Message<EventEnvelope> message = MessageBuilder.withPayload(event)
                    .setHeader("KEYS", event.getBizKey())
                    .setHeader("MESSAGE_ID", event.getMsgId())
                    .build();
            rocketMQTemplate.syncSend(topicPrefix + suffix, message);
        };
        return new OutboxPublisher(serviceName, mapper, transport, objectMapper, metrics);
    }

    @Bean
    public SettlementOutboxPublishJob settlementOutboxPublishJob(final OutboxPublisher publisher) {
        return new SettlementOutboxPublishJob(publisher);
    }

    public static final class SettlementOutboxPublishJob {
        private final OutboxPublisher publisher;

        SettlementOutboxPublishJob(final OutboxPublisher publisher) {
            this.publisher = publisher;
        }

        @Scheduled(fixedDelayString = "${mall.event.rocketmq.publish-interval-ms:1000}")
        public void publish() {
            publisher.publishPending(100);
        }
    }
}
