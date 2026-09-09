package com.mall.trade.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.trade.service.FulfillmentSnapshotService;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
import org.springframework.util.StringUtils;

/** 将 Sale 截团元数据转换为订单域实际已支付履约需求。 */
@Component
@ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}SALE_PERIOD_CLOSED",
        consumerGroup = "${mall.event.rocketmq.trade-consumer-group:mall_trade_group}_sale_closed_fulfillment",
        consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
public class SalePeriodClosedFulfillmentConsumer implements RocketMQListener<String> {
    private static final String EVENT_TYPE = "SALE_PERIOD_CLOSED";

    private final ObjectMapper objectMapper;
    private final FulfillmentSnapshotService snapshotService;
    private final EventConsumerCoordinator coordinator;

    public SalePeriodClosedFulfillmentConsumer(final ObjectMapper objectMapper,
            final FulfillmentSnapshotService snapshotService, final EventConsumeRecordMapper records,
            final ObjectProvider<EventRuntimeMetrics> metrics,
            @Value("${mall.event.rocketmq.trade-consumer-group:mall_trade_group}") final String group) {
        this.objectMapper = objectMapper;
        this.snapshotService = snapshotService;
        this.coordinator = new EventConsumerCoordinator(this::handle, records,
                group + "_sale_closed_fulfillment", metrics.getIfAvailable(EventRuntimeMetrics::noop));
    }

    @Override
    public void onMessage(final String message) {
        try {
            final JsonNode root = objectMapper.readTree(message);
            if (!EVENT_TYPE.equals(root.path("eventType").asText())) return;
            final JsonNode payload = root.path("payload").isTextual()
                    ? objectMapper.readTree(root.path("payload").asText()) : root.path("payload");
            closed(payload);
            final EventEnvelope event = new EventEnvelope(requiredText(root, "msgId"),
                    root.path("traceId").asText(null), requiredText(root, "bizKey"), EVENT_TYPE,
                    positiveInt(root, "eventVersion"), null, payload);
            final boolean consumed = coordinator.consume(event);
            final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
            if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                    || status == EventConsumerCoordinator.Status.PROCESSING)) {
                throw new IllegalStateException("履约需求快照生成未完成，等待 RocketMQ 重投");
            }
        } catch (final IOException exception) {
            throw new IllegalArgumentException("截团事件格式错误", exception);
        }
    }

    private void handle(final EventEnvelope event) {
        snapshotService.create(closed(objectMapper.valueToTree(event.getPayload())),
                event.getBizKey(), event.getEventVersion(), event.getTraceId());
    }

    private static FulfillmentSnapshotService.ClosedPeriod closed(final JsonNode payload) {
        final List<FulfillmentSnapshotService.Sku> items = new ArrayList<>();
        final JsonNode sourceItems = requiredItems(payload);
        for (final JsonNode item : sourceItems) {
            if (!item.isObject()) throw new IllegalArgumentException("事件字段非法: items");
            items.add(new FulfillmentSnapshotService.Sku(positiveLong(item, "periodSkuId"),
                    positiveLong(item, "productId"), positiveLong(item, "skuId"),
                    positiveLong(item, "supplierId"), nonNegativeDecimal(item, "purchasePrice")));
        }
        return new FulfillmentSnapshotService.ClosedPeriod(positiveLong(payload, "periodId"),
                requiredText(payload, "periodNo"), positiveLong(payload, "stockMode"),
                positiveLong(payload, "warehouseId"), nullableLong(payload, "regionId"),
                positiveLong(payload, "cityId"), LocalDate.parse(requiredText(payload, "deliveryDate")),
                LocalDateTime.parse(requiredText(payload, "cutoffAt")), items);
    }

    private static JsonNode requiredItems(final JsonNode node) {
        final JsonNode items = node.get("items");
        if (items == null || !items.isArray() || items.isEmpty()) {
            throw new IllegalArgumentException("事件字段缺失或非法: items");
        }
        return items;
    }

    private static Long positiveLong(final JsonNode node, final String field) {
        final JsonNode value = node.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() <= 0L) {
            throw new IllegalArgumentException("事件字段缺失或非法: " + field);
        }
        return value.longValue();
    }

    private static Integer positiveInt(final JsonNode node, final String field) {
        final JsonNode value = node.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() <= 0) {
            throw new IllegalArgumentException("事件字段缺失或非法: " + field);
        }
        return value.intValue();
    }

    private static Long nullableLong(final JsonNode node, final String field) {
        final JsonNode value = node.get(field);
        return value != null && value.isIntegralNumber() && value.canConvertToLong() ? value.longValue() : null;
    }

    private static String requiredText(final JsonNode node, final String field) {
        final String value = node.path(field).asText(null);
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException("事件字段缺失: " + field);
        return value;
    }

    private static BigDecimal nonNegativeDecimal(final JsonNode node, final String field) {
        final JsonNode value = node.get(field);
        if (value == null || !value.isNumber() || value.decimalValue().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("事件字段缺失或非法: " + field);
        }
        return value.decimalValue();
    }
}
