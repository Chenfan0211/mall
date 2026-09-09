package com.mall.finance.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.finance.service.SupplierSettlementBasisService;
import java.io.IOException;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** WMS 收货事实进入财务结算依据，只调用结算领域服务。 */
@Component
@ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}INBOUND_RECEIVED",
        consumerGroup = "${mall.event.rocketmq.finance-consumer-group:mall_finance_group}_inbound_received",
        consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
public class FinanceInboundReceivedConsumer implements RocketMQListener<String> {
    private final ObjectMapper objectMapper;
    private final SupplierSettlementBasisService settlementService;
    private final EventConsumerCoordinator coordinator;

    @Autowired
    public FinanceInboundReceivedConsumer(final ObjectMapper objectMapper,
            final SupplierSettlementBasisService settlementService,
            final EventConsumeRecordMapper records,
            final ObjectProvider<EventRuntimeMetrics> metrics,
            @Value("${mall.event.rocketmq.finance-consumer-group:mall_finance_group}") final String group) {
        this.objectMapper = objectMapper;
        this.settlementService = settlementService;
        this.coordinator = new EventConsumerCoordinator(this::handle, records,
                group + "_inbound_received", metrics.getIfAvailable(EventRuntimeMetrics::noop));
    }

    @Override
    public void onMessage(final String message) {
        try {
            final JsonNode node = objectMapper.readTree(message);
            if (!"INBOUND_RECEIVED".equals(node.path("eventType").asText())) return;
            final EventEnvelope event = new EventEnvelope(node.path("msgId").asText(null),
                    node.path("traceId").asText(null), node.path("bizKey").asText(null),
                    node.path("eventType").asText(null), node.path("eventVersion").asInt(1), null,
                    node.path("payload"));
            final boolean consumed = coordinator.consume(event);
            final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
            if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                    || status == EventConsumerCoordinator.Status.PROCESSING)) {
                throw new IllegalStateException("入库结算依据处理未完成，等待 RocketMQ 重投");
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("入库事件格式错误", ex);
        }
    }

    private void handle(final EventEnvelope event) {
        final JsonNode payload = objectMapper.valueToTree(event.getPayload());
        final long deliveryId = payload.path("deliveryId").asLong(0L);
        final long inboundId = payload.path("inboundId").asLong(0L);
        if (deliveryId <= 0L || inboundId <= 0L || !payload.path("items").isArray()) {
            throw new IllegalArgumentException("入库事件缺少 deliveryId、inboundId 或商品行");
        }
        for (final JsonNode item : payload.path("items")) {
            final long received = item.path("receivedQty").asLong(-1L);
            final long rejected = item.path("rejectedQty").asLong(-1L) + item.path("damagedQty").asLong(0L);
            final long itemId = item.path("inboundItemId").asLong(0L);
            final long deliveryItemId = item.path("deliveryItemId").asLong(0L);
            final long purchaseItemId = item.path("purchaseItemId").asLong(0L);
            if (itemId <= 0L || deliveryItemId <= 0L || purchaseItemId <= 0L
                    || received < 0L || rejected < 0L) {
                throw new IllegalArgumentException("入库事件商品行字段无效");
            }
            settlementService.recordInbound(deliveryId, inboundId, deliveryItemId, purchaseItemId,
                    received, rejected, event.getBizKey());
        }
    }
}
