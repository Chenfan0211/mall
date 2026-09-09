package com.mall.wms.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.api.wms.vo.WmsInboundCreateCommand;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.wms.service.WmsInboundService;
import java.io.IOException;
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

/** 送货提交事件在 WMS 领域创建唯一入库单。 */
@Component
@ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}DELIVERY_SUBMITTED",
        consumerGroup = "${mall.event.rocketmq.wms-consumer-group:mall_wms_group}_delivery_submitted",
        consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
public class WmsDeliverySubmittedConsumer implements RocketMQListener<String> {
    private final ObjectMapper objectMapper;
    private final WmsInboundService inboundService;
    private final EventConsumerCoordinator coordinator;

    @Autowired
    public WmsDeliverySubmittedConsumer(final ObjectMapper objectMapper, final WmsInboundService inboundService,
            final EventConsumeRecordMapper records, final ObjectProvider<EventRuntimeMetrics> metrics,
            @Value("${mall.event.rocketmq.wms-consumer-group:mall_wms_group}") final String group) {
        this.objectMapper = objectMapper;
        this.inboundService = inboundService;
        this.coordinator = new EventConsumerCoordinator(this::handle, records,
                group + "_delivery_submitted", metrics.getIfAvailable(EventRuntimeMetrics::noop));
    }

    @Override
    public void onMessage(final String message) {
        try {
            final JsonNode node = objectMapper.readTree(message);
            if (!"DELIVERY_SUBMITTED".equals(node.path("eventType").asText())) return;
            final EventEnvelope event = new EventEnvelope(node.path("msgId").asText(null),
                    node.path("traceId").asText(null), node.path("bizKey").asText(null),
                    node.path("eventType").asText(null), node.path("eventVersion").asInt(1), null,
                    node.path("payload"));
            final boolean consumed = coordinator.consume(event);
            final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
            if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                    || status == EventConsumerCoordinator.Status.PROCESSING)) {
                throw new IllegalStateException("送货入库命令未完成，等待 RocketMQ 重投");
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("送货提交事件格式错误", ex);
        }
    }

    private void handle(final EventEnvelope event) {
        final JsonNode payload = objectMapper.valueToTree(event.getPayload());
        final WmsInboundCreateCommand command = new WmsInboundCreateCommand();
        command.setDeliveryId(required(payload, "deliveryId"));
        command.setPurchaseId(required(payload, "purchaseId"));
        command.setSupplierId(required(payload, "supplierId"));
        command.setWarehouseId(required(payload, "warehouseId"));
        command.setSourceNo(requiredText(payload, "deliveryNo"));
        command.setIdempotentKey(event.getBizKey());
        final List<WmsInboundCreateCommand.Item> items = new ArrayList<>();
        for (final JsonNode node : payload.path("items")) {
            final WmsInboundCreateCommand.Item item = new WmsInboundCreateCommand.Item();
            item.setDeliveryItemId(required(node, "deliveryItemId"));
            item.setPurchaseItemId(required(node, "purchaseItemId"));
            item.setSkuId(required(node, "skuId"));
            item.setExpectedQty(required(node, "expectedQty"));
            items.add(item);
        }
        if (items.isEmpty()) throw new IllegalArgumentException("送货提交事件没有商品行");
        command.setItems(items);
        inboundService.createInboundForDelivery(command);
    }

    private Long required(final JsonNode node, final String field) {
        final long value = node.path(field).asLong(0L);
        if (value <= 0L) throw new IllegalArgumentException("事件字段缺失: " + field);
        return value;
    }

    private String requiredText(final JsonNode node, final String field) {
        final String value = node.path(field).asText(null);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("事件字段缺失: " + field);
        return value;
    }
}
