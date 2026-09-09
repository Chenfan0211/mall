package com.mall.finance.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.finance.service.CommissionService;
import java.math.BigDecimal;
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

/** 退款成功后的财务消费者；只调用佣金领域命令，不直接改其他领域数据。 */
@Component
@ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}REFUND_SUCCESS",
        consumerGroup = "${mall.event.rocketmq.finance-consumer-group:mall_finance_group}",
        consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
public class FinanceRefundSuccessConsumer implements RocketMQListener<String> {

    private final ObjectMapper objectMapper;
    private final CommissionService commissionService;
    private final EventConsumerCoordinator coordinator;

    @Autowired
    public FinanceRefundSuccessConsumer(final ObjectMapper objectMapper, final CommissionService commissionService,
            final EventConsumeRecordMapper recordMapper,
            final ObjectProvider<EventRuntimeMetrics> metricsProvider,
            @Value("${mall.event.rocketmq.finance-consumer-group:mall_finance_group}") final String consumerGroup) {
        this(objectMapper, commissionService, recordMapper, consumerGroup,
                metricsProvider.getIfAvailable(EventRuntimeMetrics::noop));
    }

    public FinanceRefundSuccessConsumer(final ObjectMapper objectMapper, final CommissionService commissionService,
            final EventConsumeRecordMapper recordMapper) {
        this(objectMapper, commissionService, recordMapper, "mall_finance_group", EventRuntimeMetrics.noop());
    }

    private FinanceRefundSuccessConsumer(final ObjectMapper objectMapper, final CommissionService commissionService,
            final EventConsumeRecordMapper recordMapper, final String consumerGroup,
            final EventRuntimeMetrics metrics) {
        this.objectMapper = objectMapper;
        this.commissionService = commissionService;
        this.coordinator = new EventConsumerCoordinator(this::handleRefundSuccess,
                recordMapper, consumerGroup, metrics);
    }

    @Override
    public void onMessage(final String message) {
        try {
            final JsonNode node = objectMapper.readTree(message);
            if (!"REFUND_SUCCESS".equals(node.path("eventType").asText())) {
                return;
            }
            final EventEnvelope event = new EventEnvelope(
                    node.path("msgId").asText(null), node.path("traceId").asText(null),
                    node.path("bizKey").asText(null), node.path("eventType").asText(null),
                    node.hasNonNull("eventVersion") ? node.path("eventVersion").asInt() : 1,
                    null, node.path("payload"));
            final boolean consumed = coordinator.consume(event);
            final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
            if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                    || status == EventConsumerCoordinator.Status.PROCESSING)) {
                throw new IllegalStateException("退款成功事件领域处理未完成，等待 RocketMQ 重投");
            }
        } catch (final IOException ex) {
            throw new IllegalArgumentException("退款成功事件格式错误", ex);
        }
    }

    private void handleRefundSuccess(final EventEnvelope event) {
        try {
            JsonNode payload = objectMapper.valueToTree(event.getPayload());
            if (payload.isTextual()) {
                payload = objectMapper.readTree(payload.asText());
            }
            final Long orderItemId = nullableLong(payload, "orderItemId");
            final Long afterSaleId = nullableLong(payload, "afterSaleId");
            final Long refundQty = nullableLong(payload, "refundQty");
            final BigDecimal refundAmount = nullableDecimal(payload, "refundAmount");
            final String refundNo = payload.path("refundNo").asText(null);
            if (afterSaleId == null || orderItemId == null || refundQty == null || refundQty <= 0
                    || refundAmount == null || refundAmount.compareTo(BigDecimal.ZERO) <= 0
                    || refundNo == null || refundNo.isBlank()) {
                throw new IllegalArgumentException("退款成功事件字段不完整");
            }
            final Long orderId = nullableLong(payload, "orderId");
            commissionService.clawbackByOrderItem(orderId, orderItemId, refundQty,
                    refundAmount.setScale(4), refundNo,
                    refundNo + ":" + orderItemId);
        } catch (final IOException ex) {
            throw new IllegalArgumentException("退款成功事件格式错误", ex);
        }
    }

    private Long nullableLong(final JsonNode node, final String field) {
        final JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asLong();
    }

    private BigDecimal nullableDecimal(final JsonNode node, final String field) {
        final JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.decimalValue();
    }
}
