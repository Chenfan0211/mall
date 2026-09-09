package com.mall.wms.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.wms.service.WmsFulfillmentGenerationService;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Creates WMS fulfillment documents from Trade's paid-order fulfillment snapshot. */
@Component
@ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}FULFILLMENT_REQUIRED",
        consumerGroup = "${mall.event.rocketmq.wms-consumer-group:mall_wms_group}_fulfillment_required",
        consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
public class WmsSalePeriodClosedConsumer implements RocketMQListener<String> {

    private static final long WAREHOUSE_STOCK_MODE = 1L;
    private static final long VIRTUAL_STOCK_MODE = 2L;

    private final ObjectMapper objectMapper;
    private final WmsFulfillmentGenerationService generationService;
    private final EventConsumerCoordinator coordinator;

    @Autowired
    public WmsSalePeriodClosedConsumer(final ObjectMapper objectMapper,
            final WmsFulfillmentGenerationService generationService,
            final EventConsumeRecordMapper records,
            final ObjectProvider<EventRuntimeMetrics> metrics,
            @Value("${mall.event.rocketmq.wms-consumer-group:mall_wms_group}") final String group) {
        this.objectMapper = objectMapper;
        this.generationService = generationService;
        this.coordinator = new EventConsumerCoordinator(this::handle, records,
                group + "_fulfillment_required", metrics.getIfAvailable(EventRuntimeMetrics::noop));
    }

    @Override
    public void onMessage(final String message) {
        try {
            final JsonNode root = objectMapper.readTree(message);
            if (!"FULFILLMENT_REQUIRED".equals(root.path("eventType").asText())) return;
            final JsonNode payload = root.path("payload").isTextual()
                    ? objectMapper.readTree(root.path("payload").asText()) : root.path("payload");
            final Long stockMode = required(payload, "stockMode");
            if (stockMode != WAREHOUSE_STOCK_MODE && stockMode != VIRTUAL_STOCK_MODE) {
                throw new IllegalArgumentException("事件字段非法: stockMode");
            }
            if (stockMode != WAREHOUSE_STOCK_MODE) {
                return;
            }
            command(payload);
            final EventEnvelope event = new EventEnvelope(root.path("msgId").asText(null),
                    root.path("traceId").asText(null), root.path("bizKey").asText(null),
                    root.path("eventType").asText(null), root.path("eventVersion").asInt(1), null, payload);
            final boolean consumed = coordinator.consume(event);
            final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
            if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                    || status == EventConsumerCoordinator.Status.PROCESSING)) {
                throw new IllegalStateException("截团履约生成未完成，等待 RocketMQ 重投");
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("截团事件格式错误", ex);
        }
    }

    private void handle(final EventEnvelope event) {
        final JsonNode node = objectMapper.valueToTree(event.getPayload());
        generationService.generate(command(node), event.getBizKey());
    }

    private static WmsFulfillmentGenerationService.Command command(final JsonNode node) {
        final JsonNode items = requiredItems(node);
        long requiredQty = 0L;
        try {
            for (final JsonNode item : items) {
                if (!item.isObject()) {
                    throw new IllegalArgumentException("事件字段非法: items");
                }
                required(item, "periodSkuId");
                requiredQty = Math.addExact(requiredQty, nonNegativeLong(item, "requiredQty"));
            }
        } catch (final ArithmeticException overflow) {
            throw new IllegalArgumentException("事件字段非法: items 数量溢出", overflow);
        }
        final List<WmsFulfillmentGenerationService.OrderItem> orderItems = new ArrayList<>();
        final JsonNode sourceOrderItems = node.get("orderItems");
        if (sourceOrderItems == null || !sourceOrderItems.isArray()) {
            throw new IllegalArgumentException("事件字段缺失或非法: orderItems");
        }
        long orderItemQty = 0L;
        try {
            for (final JsonNode item : sourceOrderItems) {
                if (!item.isObject()) throw new IllegalArgumentException("事件字段非法: orderItems");
                final long quantity = required(item, "requiredQty");
                orderItemQty = Math.addExact(orderItemQty, quantity);
                orderItems.add(new WmsFulfillmentGenerationService.OrderItem(
                        required(item, "orderId"), required(item, "orderItemId"),
                        required(item, "stationId"), required(item, "skuId"), quantity));
            }
        } catch (final ArithmeticException overflow) {
            throw new IllegalArgumentException("事件字段非法: orderItems 数量溢出", overflow);
        }
        if (requiredQty != orderItemQty) {
            throw new IllegalArgumentException("事件字段非法: 汇总数量与订单商品行不一致");
        }
        return new WmsFulfillmentGenerationService.Command(
                required(node, "periodId"), requiredText(node, "periodNo"), required(node, "stockMode"),
                required(node, "warehouseId"), LocalDate.parse(requiredText(node, "deliveryDate")), requiredQty,
                List.copyOf(orderItems));
    }

    private static Long required(final JsonNode node, final String field) {
        final JsonNode value = node.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()
                || value.longValue() <= 0L) {
            throw new IllegalArgumentException("事件字段缺失或非法: " + field);
        }
        return value.longValue();
    }

    private static String requiredText(final JsonNode node, final String field) {
        final String value = node.path(field).asText(null);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("事件字段缺失: " + field);
        return value;
    }

    private static long nonNegativeLong(final JsonNode node, final String field) {
        final JsonNode value = node.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()
                || value.longValue() < 0L) {
            throw new IllegalArgumentException("事件字段缺失或非法: " + field);
        }
        return value.longValue();
    }

    private static JsonNode requiredItems(final JsonNode node) {
        final JsonNode items = node.get("items");
        if (items == null || !items.isArray()) {
            throw new IllegalArgumentException("事件字段缺失或非法: items");
        }
        return items;
    }
}
