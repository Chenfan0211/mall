package com.mall.wms.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.wms.service.WmsInventoryEventCommandService;
import java.io.IOException;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}INVENTORY_SALE_CONFIRM_REQUESTED",
        consumerGroup = "${mall.event.rocketmq.wms-consumer-group:mall_wms_group}_inventory_sale",
        consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
public class InventorySaleConfirmRequestedConsumer implements RocketMQListener<String> {
    private final ObjectMapper objectMapper;
    private final WmsInventoryEventCommandService commandService;
    private final EventConsumerCoordinator coordinator;

    public InventorySaleConfirmRequestedConsumer(final ObjectMapper objectMapper,
            final WmsInventoryEventCommandService commandService, final EventConsumeRecordMapper records,
            final ObjectProvider<EventRuntimeMetrics> metrics,
            @Value("${mall.event.rocketmq.wms-consumer-group:mall_wms_group}") final String group) {
        this.objectMapper = objectMapper;
        this.commandService = commandService;
        this.coordinator = new EventConsumerCoordinator(this::handle, records,
                group + "_inventory_sale", metrics.getIfAvailable(EventRuntimeMetrics::noop));
    }

    @Override
    public void onMessage(final String message) {
        try {
            final JsonNode node = objectMapper.readTree(message);
            if (!"INVENTORY_SALE_CONFIRM_REQUESTED".equals(node.path("eventType").asText())) return;
            final JsonNode payload = InventoryEventPayload.payload(objectMapper, node);
            InventoryEventPayload.requiredText(payload, "orderNo");
            InventoryEventPayload.requiredText(payload, "idempotentKey");
            InventoryEventPayload.requiredItems(payload);
            final EventEnvelope event = new EventEnvelope(node.path("msgId").asText(null),
                    node.path("traceId").asText(null), node.path("bizKey").asText(null),
                    "INVENTORY_SALE_CONFIRM_REQUESTED", node.path("eventVersion").asInt(1), null,
                    payload);
            final boolean consumed = coordinator.consume(event);
            final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
            if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                    || status == EventConsumerCoordinator.Status.PROCESSING)) {
                throw new IllegalStateException("库存转已售待重试");
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("库存转已售事件格式错误", exception);
        }
    }

    private void handle(final EventEnvelope event) {
        final JsonNode payload = objectMapper.valueToTree(event.getPayload());
        commandService.confirmSold(InventoryEventPayload.requiredText(payload, "orderNo"),
                InventoryEventPayload.requiredText(payload, "idempotentKey"),
                InventoryEventPayload.requiredItems(payload));
    }
}
