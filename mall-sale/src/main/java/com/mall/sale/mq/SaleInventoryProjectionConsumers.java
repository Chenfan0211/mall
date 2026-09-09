package com.mall.sale.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.sale.service.SaleInventoryProjectionService;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Keeps the Sale availability projection in sync with authoritative WMS result events. */
public final class SaleInventoryProjectionConsumers {
    private SaleInventoryProjectionConsumers() { }

    private abstract static class Base implements RocketMQListener<String> {
        private final String eventType;
        private final ObjectMapper objectMapper;
        private final SaleInventoryProjectionService service;
        private final EventConsumerCoordinator coordinator;

        private Base(final String eventType, final ObjectMapper objectMapper,
                final SaleInventoryProjectionService service, final EventConsumerCoordinator coordinator) {
            this.eventType = eventType;
            this.objectMapper = objectMapper;
            this.service = service;
            this.coordinator = coordinator;
        }

        private Base(final String eventType, final ObjectMapper objectMapper,
                final SaleInventoryProjectionService service, final EventConsumeRecordMapper records,
                final ObjectProvider<EventRuntimeMetrics> metrics, final String group) {
            this(eventType, objectMapper, service, new EventConsumerCoordinator(
                    event -> apply(service, eventType, objectMapper.valueToTree(event.getPayload())),
                    records, group + "_" + eventType.toLowerCase(),
                    metrics.getIfAvailable(EventRuntimeMetrics::noop), objectMapper));
        }

        private Base(final String eventType, final ObjectMapper objectMapper,
                final SaleInventoryProjectionService service) {
            this(eventType, objectMapper, service, new EventConsumerCoordinator(
                    event -> apply(service, eventType, objectMapper.valueToTree(event.getPayload()))));
        }

        @Override
        public void onMessage(final String message) {
            try {
                final JsonNode root = objectMapper.readTree(message);
                if (!eventType.equals(root.path("eventType").asText())) return;
                final JsonNode payload = root.path("payload").isTextual()
                        ? objectMapper.readTree(root.path("payload").asText()) : root.path("payload");
                items(payload);
                final EventEnvelope event = new EventEnvelope(root.path("msgId").asText(null),
                        root.path("traceId").asText(null), root.path("bizKey").asText(null), eventType,
                        root.path("eventVersion").asInt(1), null, payload);
                final boolean consumed = coordinator.consume(event);
                final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
                if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                        || status == EventConsumerCoordinator.Status.PROCESSING)) {
                    throw new IllegalStateException("Sale 库存投影未完成，等待 RocketMQ 重投");
                }
            } catch (final IOException exception) {
                throw new IllegalArgumentException("库存投影事件格式错误", exception);
            }
        }

        private static void apply(final SaleInventoryProjectionService service, final String eventType,
                final JsonNode payload) {
            service.apply(eventType, items(payload));
        }

        private static List<SaleInventoryProjectionService.Item> items(final JsonNode payload) {
            final JsonNode rows = payload == null ? null : payload.get("items");
            if (rows == null || !rows.isArray() || rows.isEmpty()) {
                throw new IllegalArgumentException("库存投影事件缺少 items");
            }
            final List<SaleInventoryProjectionService.Item> result = new ArrayList<>();
            for (final JsonNode row : rows) {
                final Long periodId = positiveLong(row, "periodId");
                final Long skuId = positiveLong(row, "skuId");
                final Long quantity = positiveLong(row, "quantity");
                result.add(new SaleInventoryProjectionService.Item(periodId, skuId, quantity));
            }
            return result;
        }

        private static Long positiveLong(final JsonNode row, final String field) {
            final JsonNode value = row == null ? null : row.get(field);
            if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()
                    || value.longValue() <= 0L) {
                throw new IllegalArgumentException("库存投影事件字段非法: " + field);
            }
            return value.longValue();
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}INVENTORY_LOCKED",
            consumerGroup = "${mall.event.rocketmq.sale-consumer-group:mall_sale_group}_inventory_locked",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class Locked extends Base {
        public Locked(final ObjectMapper objectMapper, final SaleInventoryProjectionService service,
                final EventConsumeRecordMapper records, final ObjectProvider<EventRuntimeMetrics> metrics,
                @Value("${mall.event.rocketmq.sale-consumer-group:mall_sale_group}") final String group) {
            super("INVENTORY_LOCKED", objectMapper, service, records, metrics, group);
        }
        Locked(final ObjectMapper objectMapper, final SaleInventoryProjectionService service) {
            super("INVENTORY_LOCKED", objectMapper, service);
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}INVENTORY_RELEASED",
            consumerGroup = "${mall.event.rocketmq.sale-consumer-group:mall_sale_group}_inventory_released",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class Released extends Base {
        public Released(final ObjectMapper objectMapper, final SaleInventoryProjectionService service,
                final EventConsumeRecordMapper records, final ObjectProvider<EventRuntimeMetrics> metrics,
                @Value("${mall.event.rocketmq.sale-consumer-group:mall_sale_group}") final String group) {
            super("INVENTORY_RELEASED", objectMapper, service, records, metrics, group);
        }
        Released(final ObjectMapper objectMapper, final SaleInventoryProjectionService service) {
            super("INVENTORY_RELEASED", objectMapper, service);
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}INVENTORY_SOLD",
            consumerGroup = "${mall.event.rocketmq.sale-consumer-group:mall_sale_group}_inventory_sold",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class Sold extends Base {
        public Sold(final ObjectMapper objectMapper, final SaleInventoryProjectionService service,
                final EventConsumeRecordMapper records, final ObjectProvider<EventRuntimeMetrics> metrics,
                @Value("${mall.event.rocketmq.sale-consumer-group:mall_sale_group}") final String group) {
            super("INVENTORY_SOLD", objectMapper, service, records, metrics, group);
        }
        Sold(final ObjectMapper objectMapper, final SaleInventoryProjectionService service) {
            super("INVENTORY_SOLD", objectMapper, service);
        }
    }
}
