package com.mall.wms.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.wms.service.WmsInventoryEventCommandService;
import com.mall.wms.service.WmsInventoryEventCommandService.InventoryLockEventItem;
import java.io.IOException;
import java.util.List;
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
@RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}INVENTORY_LOCK_REQUESTED",
        consumerGroup = "${mall.event.rocketmq.wms-consumer-group:mall_wms_group}_inventory_lock",
        consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
public class InventoryLockRequestedConsumer implements RocketMQListener<String> {
    private final ObjectMapper objectMapper;
    private final WmsInventoryEventCommandService commandService;
    private final EventConsumerCoordinator coordinator;

    public InventoryLockRequestedConsumer(final ObjectMapper objectMapper,
            final WmsInventoryEventCommandService commandService, final EventConsumeRecordMapper records,
            final ObjectProvider<EventRuntimeMetrics> metrics,
            @Value("${mall.event.rocketmq.wms-consumer-group:mall_wms_group}") final String group) {
        this.objectMapper = objectMapper;
        this.commandService = commandService;
        this.coordinator = new EventConsumerCoordinator(this::handle, records,
                group + "_inventory_lock", metrics.getIfAvailable(EventRuntimeMetrics::noop));
    }

    @Override
    public void onMessage(final String message) {
        try {
            final JsonNode root = objectMapper.readTree(message);
            if (!"INVENTORY_LOCK_REQUESTED".equals(root.path("eventType").asText())) return;
            final JsonNode payload = InventoryEventPayload.payload(objectMapper, root);
            final String orderNo = InventoryEventPayload.requiredText(payload, "orderNo");
            InventoryEventPayload.requiredText(payload, "idempotentKey");
            InventoryEventPayload.requiredItems(payload);
            final EventEnvelope event = new EventEnvelope(root.path("msgId").asText(null),
                    root.path("traceId").asText(null), orderNo,
                    "INVENTORY_LOCK_REQUESTED", root.path("eventVersion").asInt(1), null, payload);
            final boolean consumed = coordinator.consume(event);
            final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
            if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                    || status == EventConsumerCoordinator.Status.PROCESSING)) {
                throw new IllegalStateException("库存锁定待重试");
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("库存锁定事件格式错误", exception);
        }
    }

    private void handle(final EventEnvelope event) {
        final JsonNode payload = objectMapper.valueToTree(event.getPayload());
        final String orderNo = InventoryEventPayload.requiredText(payload, "orderNo");
        final String idempotentKey = InventoryEventPayload.requiredText(payload, "idempotentKey");
        final List<InventoryLockEventItem> items = InventoryEventPayload.requiredItems(payload);
        try {
            commandService.lock(orderNo, idempotentKey, items);
        } catch (BusinessException exception) {
            final String code = exception.getErrorCode().getCode();
            if (!CommonErrorCode.PARAM_ERROR.getCode().equals(code)
                    && !CommonErrorCode.CONFLICT.getCode().equals(code)) {
                throw exception;
            }
            final String reason = exception.getMessage() == null ? "库存锁定失败" : exception.getMessage();
            commandService.publishLockFailed(orderNo, idempotentKey, items,
                    reason.length() <= 500 ? reason : reason.substring(0, 500));
        }
    }
}
