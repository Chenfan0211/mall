package com.mall.operation.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.common.event.OutboxEventMapper;
import com.mall.common.event.OutboxPublisher;
import io.micrometer.core.instrument.MeterRegistry;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** 聚合服务中的 Outbox 发布器；未启用 RocketMQ 时事件保留在待发布状态。 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
public class MallEventRuntimeConfiguration {

    @Bean
    public MallEventProducer mallEventProducer(final RocketMQTemplate rocketMQTemplate,
            @Value("${mall.event.rocketmq.topic-prefix:MALL_}") final String topicPrefix) {
        return new MallEventProducer(topicPrefix, rocketMQTemplate);
    }

    @Bean
    public EventRuntimeMetrics mallEventRuntimeMetrics(final ObjectProvider<MeterRegistry> registryProvider) {
        final MeterRegistry registry = registryProvider.getIfAvailable();
        return registry == null ? EventRuntimeMetrics.noop() : new MicrometerEventRuntimeMetrics(registry);
    }

    @Bean
    @Primary
    public OutboxPublisher mallOutboxPublisher(final OutboxEventMapper mapper,
            final MallEventProducer producer, final EventRuntimeMetrics metrics,
            @Value("${spring.application.name}") final String serviceName) {
        return new OutboxPublisher(serviceName, mapper, producer, new ObjectMapper().findAndRegisterModules(), metrics);
    }

    @Bean
    public OutboxPublishJob outboxPublishJob(final OutboxPublisher publisher) {
        return new OutboxPublishJob(publisher);
    }

    public static final class OutboxPublishJob {
        private final OutboxPublisher publisher;

        public OutboxPublishJob(final OutboxPublisher publisher) {
            this.publisher = publisher;
        }

        @Scheduled(fixedDelayString = "${mall.event.rocketmq.publish-interval-ms:1000}")
        public void publish() {
            publisher.publishPending(100);
        }
    }
}
