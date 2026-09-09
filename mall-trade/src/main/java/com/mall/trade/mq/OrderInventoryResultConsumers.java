package com.mall.trade.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.trade.service.OrderInventorySagaService;
import java.io.IOException;
import java.util.function.Consumer;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** WMS 库存结果由 Trade 唯一消费并更新订单 Saga。 */
public final class OrderInventoryResultConsumers {
    private OrderInventoryResultConsumers() { }

    private abstract static class Base implements RocketMQListener<String> {
        private final String eventType;
        private final ObjectMapper objectMapper;
        private final EventConsumerCoordinator coordinator;

        private Base(final String eventType, final ObjectMapper objectMapper,
                final EventConsumeRecordMapper records, final ObjectProvider<EventRuntimeMetrics> metrics,
                final String group, final Consumer<JsonNode> handler) {
            this.eventType = eventType;
            this.objectMapper = objectMapper;
            this.coordinator = new EventConsumerCoordinator(event -> {
                final JsonNode payload = objectMapper.valueToTree(event.getPayload());
                handler.accept(payload);
            }, records, group + "_" + eventType.toLowerCase(), metrics.getIfAvailable(EventRuntimeMetrics::noop));
        }

        @Override
        public void onMessage(final String message) {
            try {
                final JsonNode node = objectMapper.readTree(message);
                if (!eventType.equals(node.path("eventType").asText())) return;
                final JsonNode payload = node.path("payload").isTextual()
                        ? objectMapper.readTree(node.path("payload").asText()) : node.path("payload");
                final EventEnvelope event = new EventEnvelope(node.path("msgId").asText(null),
                        node.path("traceId").asText(null), node.path("bizKey").asText(null), eventType,
                        node.path("eventVersion").asInt(1), null, payload);
                final boolean consumed = coordinator.consume(event);
                final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
                if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                        || status == EventConsumerCoordinator.Status.PROCESSING)) {
                    throw new IllegalStateException("订单库存结果待重试");
                }
            } catch (IOException exception) {
                throw new IllegalArgumentException("订单库存结果事件格式错误", exception);
            }
        }
    }

    private static String required(final JsonNode payload, final String field) {
        final String value = payload.path(field).asText(null);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("库存结果事件缺少 " + field);
        return value;
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}INVENTORY_LOCKED",
            consumerGroup = "${mall.event.rocketmq.trade-consumer-group:mall_trade_group}_inventory_locked",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class Locked extends Base {
        public Locked(final ObjectMapper objectMapper, final OrderInventorySagaService service,
                final EventConsumeRecordMapper records, final ObjectProvider<EventRuntimeMetrics> metrics,
                @Value("${mall.event.rocketmq.trade-consumer-group:mall_trade_group}") final String group) {
            super("INVENTORY_LOCKED", objectMapper, records, metrics, group,
                    payload -> service.markLocked(required(payload, "orderNo")));
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}INVENTORY_LOCK_FAILED",
            consumerGroup = "${mall.event.rocketmq.trade-consumer-group:mall_trade_group}_inventory_lock_failed",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class LockFailed extends Base {
        public LockFailed(final ObjectMapper objectMapper, final OrderInventorySagaService service,
                final EventConsumeRecordMapper records, final ObjectProvider<EventRuntimeMetrics> metrics,
                @Value("${mall.event.rocketmq.trade-consumer-group:mall_trade_group}") final String group) {
            super("INVENTORY_LOCK_FAILED", objectMapper, records, metrics, group,
                    payload -> service.markLockFailed(required(payload, "orderNo"), required(payload, "reason")));
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}INVENTORY_RELEASED",
            consumerGroup = "${mall.event.rocketmq.trade-consumer-group:mall_trade_group}_inventory_released",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class Released extends Base {
        public Released(final ObjectMapper objectMapper, final OrderInventorySagaService service,
                final EventConsumeRecordMapper records, final ObjectProvider<EventRuntimeMetrics> metrics,
                @Value("${mall.event.rocketmq.trade-consumer-group:mall_trade_group}") final String group) {
            super("INVENTORY_RELEASED", objectMapper, records, metrics, group,
                    payload -> service.markReleased(required(payload, "orderNo")));
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}INVENTORY_SOLD",
            consumerGroup = "${mall.event.rocketmq.trade-consumer-group:mall_trade_group}_inventory_sold",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class Sold extends Base {
        public Sold(final ObjectMapper objectMapper, final OrderInventorySagaService service,
                final EventConsumeRecordMapper records, final ObjectProvider<EventRuntimeMetrics> metrics,
                @Value("${mall.event.rocketmq.trade-consumer-group:mall_trade_group}") final String group) {
            super("INVENTORY_SOLD", objectMapper, records, metrics, group,
                    payload -> service.markSold(required(payload, "orderNo")));
        }
    }
}
