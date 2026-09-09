package com.mall.supplier.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.supplier.service.PurchaseGenerationService;
import java.io.IOException;
import java.math.BigDecimal;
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

/** Creates supplier purchases from Trade's immutable paid-order fulfillment snapshot. */
@Component
@ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}FULFILLMENT_REQUIRED",
        consumerGroup = "${mall.event.rocketmq.supplier-consumer-group:mall_supplier_group}_fulfillment_required",
        consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
public class SupplierSalePeriodClosedConsumer implements RocketMQListener<String> {

    private static final long WAREHOUSE_STOCK_MODE = 1L;
    private static final long VIRTUAL_STOCK_MODE = 2L;

    private final ObjectMapper objectMapper;
    private final PurchaseGenerationService generationService;
    private final EventConsumerCoordinator coordinator;

    @Autowired
    public SupplierSalePeriodClosedConsumer(final ObjectMapper objectMapper,
            final PurchaseGenerationService generationService,
            final EventConsumeRecordMapper records,
            final ObjectProvider<EventRuntimeMetrics> metrics,
            @Value("${mall.event.rocketmq.supplier-consumer-group:mall_supplier_group}") final String group) {
        this.objectMapper = objectMapper;
        this.generationService = generationService;
        this.coordinator = new EventConsumerCoordinator(this::handle, records,
                group + "_fulfillment_required", metrics.getIfAvailable(EventRuntimeMetrics::noop));
    }

    @Override
    public void onMessage(final String message) {
        try {
            final JsonNode root = objectMapper.readTree(message);
            if (!"FULFILLMENT_REQUIRED".equals(root.path("eventType").asText())) {
                return;
            }
            final JsonNode eventPayload = payload(root);
            final Long stockMode = required(eventPayload, "stockMode");
            if (stockMode != WAREHOUSE_STOCK_MODE && stockMode != VIRTUAL_STOCK_MODE) {
                throw new IllegalArgumentException("事件字段非法: stockMode");
            }
            if (stockMode != VIRTUAL_STOCK_MODE) {
                return;
            }
            command(eventPayload);
            final EventEnvelope event = new EventEnvelope(root.path("msgId").asText(null),
                    root.path("traceId").asText(null), root.path("bizKey").asText(null),
                    root.path("eventType").asText(null), root.path("eventVersion").asInt(1), null,
                    eventPayload);
            final boolean consumed = coordinator.consume(event);
            final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
            if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                    || status == EventConsumerCoordinator.Status.PROCESSING)) {
                throw new IllegalStateException("截团采购生成未完成，等待 RocketMQ 重投");
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("截团事件格式错误", ex);
        }
    }

    private void handle(final EventEnvelope event) {
        final JsonNode node = objectMapper.valueToTree(event.getPayload());
        generationService.generate(command(node), event.getBizKey());
    }

    private static PurchaseGenerationService.Command command(final JsonNode node) {
        final JsonNode sourceItems = requiredItems(node);
        final List<PurchaseGenerationService.Item> items = new ArrayList<>();
        for (final JsonNode item : sourceItems) {
            if (!item.isObject()) {
                throw new IllegalArgumentException("事件字段非法: items");
            }
            items.add(new PurchaseGenerationService.Item(required(item, "periodSkuId"),
                    required(item, "productId"), required(item, "skuId"), required(item, "supplierId"),
                    decimal(item, "purchasePrice"), nonNegativeLong(item, "requiredQty")));
        }
        return new PurchaseGenerationService.Command(
                required(node, "periodId"), requiredText(node, "periodNo"), required(node, "stockMode"),
                required(node, "warehouseId"), nullableLong(node, "regionId"), required(node, "cityId"),
                LocalDate.parse(requiredText(node, "deliveryDate")), items);
    }

    private JsonNode payload(final JsonNode root) throws IOException {
        final JsonNode payload = root.path("payload");
        return payload.isTextual() ? objectMapper.readTree(payload.asText()) : payload;
    }

    private static Long required(final JsonNode node, final String field) {
        final JsonNode value = node.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()
                || value.longValue() <= 0L) {
            throw new IllegalArgumentException("事件字段缺失或非法: " + field);
        }
        return value.longValue();
    }

    private static Long nullableLong(final JsonNode node, final String field) {
        return node.path(field).isNumber() ? node.path(field).asLong() : null;
    }

    private static String requiredText(final JsonNode node, final String field) {
        final String value = node.path(field).asText(null);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("事件字段缺失: " + field);
        return value;
    }

    private static BigDecimal decimal(final JsonNode node, final String field) {
        final JsonNode value = node.get(field);
        if (value == null || !value.isNumber() || value.decimalValue().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("事件字段缺失或非法: " + field);
        }
        return value.decimalValue();
    }

    private static Long nonNegativeLong(final JsonNode node, final String field) {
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
