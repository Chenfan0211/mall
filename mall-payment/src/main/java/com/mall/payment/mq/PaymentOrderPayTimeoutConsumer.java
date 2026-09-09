package com.mall.payment.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.payment.service.PaymentCommandService;
import java.io.IOException;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** 订单超时关闭后，由支付领域幂等关闭仍处于待支付或处理中的支付单。 */
@Component
@ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}ORDER_PAY_TIMEOUT",
        consumerGroup = "${mall.event.rocketmq.payment-consumer-group:mall_payment_group}_order_pay_timeout",
        consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
public class PaymentOrderPayTimeoutConsumer implements RocketMQListener<String> {
    private final ObjectMapper objectMapper;
    private final PaymentCommandService commandService;
    private final EventConsumerCoordinator coordinator;

    @org.springframework.beans.factory.annotation.Autowired
    public PaymentOrderPayTimeoutConsumer(final ObjectMapper objectMapper,
            final PaymentCommandService commandService, final EventConsumeRecordMapper records,
            final ObjectProvider<EventRuntimeMetrics> metrics,
            @Value("${mall.event.rocketmq.payment-consumer-group:mall_payment_group}") final String group) {
        this(objectMapper, commandService, records,
                metrics.getIfAvailable(EventRuntimeMetrics::noop), group);
    }

    PaymentOrderPayTimeoutConsumer(final ObjectMapper objectMapper,
            final PaymentCommandService commandService, final EventConsumeRecordMapper records,
            final EventRuntimeMetrics metrics, final String group) {
        this.objectMapper = objectMapper;
        this.commandService = commandService;
        this.coordinator = new EventConsumerCoordinator(this::handle, records,
                group + "_order_pay_timeout", metrics);
    }

    @Override
    public void onMessage(final String message) {
        try {
            final JsonNode node = objectMapper.readTree(message);
            if (!"ORDER_PAY_TIMEOUT".equals(node.path("eventType").asText())) return;
            final EventEnvelope event = new EventEnvelope(node.path("msgId").asText(null),
                    node.path("traceId").asText(null), node.path("bizKey").asText(null),
                    node.path("eventType").asText(null), node.path("eventVersion").asInt(1), null,
                    node.path("payload"));
            final boolean consumed = coordinator.consume(event);
            final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
            if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                    || status == EventConsumerCoordinator.Status.PROCESSING)) {
                throw new IllegalStateException("支付超时关闭未完成，等待 RocketMQ 重投");
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("支付超时事件格式错误", exception);
        }
    }

    private void handle(final EventEnvelope event) {
        final JsonNode payload = objectMapper.valueToTree(event.getPayload());
        final String orderNo = payload.path("orderNo").asText(null);
        if (orderNo == null || orderNo.isBlank()) {
            throw new IllegalArgumentException("支付超时事件缺少 orderNo");
        }
        commandService.closeForOrderTimeout(orderNo);
    }
}
