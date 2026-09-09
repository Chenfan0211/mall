package com.mall.settlement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.api.supplier.vo.DeliveryInboundResultVO;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.supplier.service.DeliveryService;
import java.util.ArrayList;
import java.util.List;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Supplier event consumers. They invoke domain services and keep cross-domain writes out of listeners. */
public final class SupplierEventListeners {
    private SupplierEventListeners() { }

    private abstract static class Base implements RocketMQListener<String> {
        private final ObjectMapper mapper;
        private final EventConsumerCoordinator coordinator;
        private final String type;

        Base(final String type, final ObjectMapper mapper, final EventConsumeRecordMapper records,
                final EventRuntimeMetrics metrics, final String group, final EventConsumerCoordinator.EventHandler handler) {
            this.type = type;
            this.mapper = mapper;
            this.coordinator = new EventConsumerCoordinator(handler, records, group + "_" + type.toLowerCase(), metrics);
        }

        @Override
        public void onMessage(final String message) {
            try {
                final JsonNode node = mapper.readTree(message);
                final EventEnvelope event = new EventEnvelope(node.path("msgId").asText(null),
                        node.path("traceId").asText(null), node.path("bizKey").asText(null),
                        node.path("eventType").asText(null), node.path("eventVersion").asInt(1), null,
                        node.path("payload"));
                if (!type.equals(event.getEventType())) throw new IllegalArgumentException("事件类型与 Topic 不匹配");
                final boolean done = coordinator.consume(event);
                final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
                if (!done && (status == EventConsumerCoordinator.Status.RETRY || status == EventConsumerCoordinator.Status.PROCESSING)) {
                    throw new IllegalStateException(type + " 领域处理未完成，等待重试");
                }
            } catch (final java.io.IOException ex) {
                throw new IllegalArgumentException("供应商事件信封格式错误", ex);
            }
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}INBOUND_RECEIVED",
            consumerGroup = "${mall.event.rocketmq.consumer-group:mall_settlement_group}_inbound_received",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class InboundReceivedListener extends Base {
        public InboundReceivedListener(final ObjectMapper mapper, final EventConsumeRecordMapper records,
                final EventRuntimeMetrics metrics, final DeliveryService deliveries,
                @Value("${mall.event.rocketmq.consumer-group:mall_settlement_group}") final String group) {
            super("INBOUND_RECEIVED", mapper, records, metrics, group, event -> {
                final JsonNode payload = mapper.valueToTree(event.getPayload());
                final long deliveryId = payload.path("deliveryId").asLong(0);
                if (deliveryId <= 0) throw new IllegalArgumentException("送货单ID缺失");
                final DeliveryInboundResultVO command = new DeliveryInboundResultVO();
                command.setDeliveryId(deliveryId);
                command.setIdempotentKey("WMS:" + event.getBizKey());
                final List<DeliveryInboundResultVO.Item> inboundItems = new ArrayList<>();
                for (final JsonNode item : payload.path("items")) {
                    final long deliveryItemId = item.path("deliveryItemId").asLong(0L);
                    final long received = item.path("receivedQty").asLong(-1L);
                    final long rejected = item.path("rejectedQty").asLong(-1L);
                    final long damaged = item.path("damagedQty").asLong(0L);
                    if (deliveryItemId <= 0L || received < 0L || rejected < 0L || damaged < 0L) {
                        throw new IllegalArgumentException("入库事件商品行字段无效");
                    }
                    final DeliveryInboundResultVO.Item target = new DeliveryInboundResultVO.Item();
                    target.setDeliveryItemId(deliveryItemId);
                    target.setReceivedQty(received);
                    target.setRejectedQty(rejected + damaged);
                    target.setDiffReason(item.path("diffReason").asText(null));
                    inboundItems.add(target);
                }
                if (inboundItems.isEmpty()) throw new IllegalArgumentException("入库事件没有商品行");
                command.setItems(inboundItems);
                deliveries.applyInboundResultFromWms(command);
            });
        }
    }
}
