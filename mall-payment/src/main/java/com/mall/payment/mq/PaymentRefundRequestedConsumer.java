package com.mall.payment.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.payment.service.RefundSubmissionOrchestrator;
import java.io.IOException;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** 微信退款提交只由持久化事件驱动，HTTP 事务不直接调用渠道。 */
@Component
@ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}REFUND_REQUESTED",
        consumerGroup = "${mall.event.rocketmq.payment-consumer-group:mall_payment_group}_refund_requested",
        consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
public class PaymentRefundRequestedConsumer implements RocketMQListener<String> {
    private final ObjectMapper objectMapper;
    private final RefundSubmissionOrchestrator refundSubmissionOrchestrator;
    private final EventConsumerCoordinator coordinator;

    public PaymentRefundRequestedConsumer(final ObjectMapper objectMapper,
            final RefundSubmissionOrchestrator refundSubmissionOrchestrator,
            final EventConsumeRecordMapper records,
            final ObjectProvider<EventRuntimeMetrics> metrics,
            @Value("${mall.event.rocketmq.payment-consumer-group:mall_payment_group}") final String group) {
        this.objectMapper = objectMapper;
        this.refundSubmissionOrchestrator = refundSubmissionOrchestrator;
        this.coordinator = new EventConsumerCoordinator(this::handle, records,
                group + "_refund_requested", metrics.getIfAvailable(EventRuntimeMetrics::noop));
    }

    @Override
    public void onMessage(final String message) {
        try {
            final JsonNode node = objectMapper.readTree(message);
            if (!"REFUND_REQUESTED".equals(node.path("eventType").asText())) return;
            final EventEnvelope event = new EventEnvelope(node.path("msgId").asText(null),
                    node.path("traceId").asText(null), node.path("bizKey").asText(null),
                    node.path("eventType").asText(null), node.path("eventVersion").asInt(1), null,
                    node.path("payload"));
            final boolean consumed = coordinator.consume(event);
            final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
            if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                    || status == EventConsumerCoordinator.Status.PROCESSING)) {
                throw new IllegalStateException("退款提交未完成，等待 RocketMQ 重投");
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("退款请求事件格式错误", exception);
        }
    }

    private void handle(final EventEnvelope event) {
        final JsonNode payload = objectMapper.valueToTree(event.getPayload());
        final long refundId = payload.path("refundId").asLong(0L);
        if (refundId <= 0L) throw new IllegalArgumentException("退款请求事件缺少 refundId");
        refundSubmissionOrchestrator.submitRefund(refundId);
    }
}
