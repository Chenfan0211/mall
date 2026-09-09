package com.mall.finance.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.finance.service.CommissionService;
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

/** Completes commission split only after the trade domain publishes ORDER_COMPLETED. */
@Component
@ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}ORDER_COMPLETED",
        consumerGroup = "${mall.event.rocketmq.finance-consumer-group:mall_finance_group}_order_completed",
        consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
public class FinanceOrderCompletedConsumer implements RocketMQListener<String> {
    private final ObjectMapper objectMapper;
    private final CommissionService commissionService;
    private final EventConsumerCoordinator coordinator;

    @Autowired
    public FinanceOrderCompletedConsumer(final ObjectMapper objectMapper, final CommissionService commissionService,
            final EventConsumeRecordMapper records, final ObjectProvider<EventRuntimeMetrics> metrics,
            @Value("${mall.event.rocketmq.finance-consumer-group:mall_finance_group}") final String group) {
        this.objectMapper = objectMapper;
        this.commissionService = commissionService;
        this.coordinator = new EventConsumerCoordinator(this::handle, records,
                group + "_order_completed", metrics.getIfAvailable(EventRuntimeMetrics::noop));
    }

    @Override
    public void onMessage(final String message) {
        try {
            final JsonNode node = objectMapper.readTree(message);
            if (!"ORDER_COMPLETED".equals(node.path("eventType").asText())) return;
            final EventEnvelope event = new EventEnvelope(node.path("msgId").asText(null),
                    node.path("traceId").asText(null), node.path("bizKey").asText(null),
                    node.path("eventType").asText(null), node.path("eventVersion").asInt(1), null,
                    node.path("payload"));
            final boolean consumed = coordinator.consume(event);
            final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
            if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                    || status == EventConsumerCoordinator.Status.PROCESSING)) {
                throw new IllegalStateException("订单完成分账待重试");
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("订单完成事件格式错误", ex);
        }
    }

    private void handle(final EventEnvelope event) {
        final JsonNode payload = objectMapper.valueToTree(event.getPayload());
        final long orderId = payload.path("orderId").asLong(payload.path("id").asLong(0));
        if (orderId <= 0) throw new IllegalArgumentException("订单ID缺失");
        commissionService.settleCompletedOrder(orderId, event.getBizKey());
    }
}
