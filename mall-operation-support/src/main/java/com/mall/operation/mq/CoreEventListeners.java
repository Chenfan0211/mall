package com.mall.operation.mq;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import java.util.Locale;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** 核心事件的运行时 listener；幂等和重试统一落 evt_consume_record。 */
public final class CoreEventListeners {

    private CoreEventListeners() {
    }

    private abstract static class BaseListener implements RocketMQListener<String> {
        private final String eventType;
        private final ObjectMapper objectMapper;
        private final EventConsumerCoordinator coordinator;

        private BaseListener(final String eventType, final ObjectMapper objectMapper,
                final CoreEventDispatchService dispatchService, final EventConsumeRecordMapper mapper,
                final EventRuntimeMetrics metrics, final String consumerGroupPrefix) {
            this.eventType = eventType;
            this.objectMapper = objectMapper;
            this.coordinator = new EventConsumerCoordinator(dispatchService::handle, mapper,
                    consumerGroupPrefix + "_" + eventType.toLowerCase(Locale.ROOT), metrics);
        }

        @Override
        public void onMessage(final String message) {
            final EventEnvelope event = parse(message);
            if (!eventType.equals(event.getEventType())) {
                throw new IllegalArgumentException("事件类型与 Topic 不匹配: " + event.getEventType());
            }
            final boolean consumed = coordinator.consume(event);
            final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
            if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                    || status == EventConsumerCoordinator.Status.PROCESSING)) {
                throw new IllegalStateException(eventType + " 领域处理未完成，等待 RocketMQ 重投");
            }
        }

        private EventEnvelope parse(final String message) {
            try {
                final JsonNode node = objectMapper.readTree(message);
                return new EventEnvelope(
                        node.path("msgId").asText(null), node.path("traceId").asText(null),
                        node.path("bizKey").asText(null), node.path("eventType").asText(null),
                        node.hasNonNull("eventVersion") ? node.path("eventVersion").asInt() : 1,
                        null, node.path("payload"));
            } catch (final JsonProcessingException ex) {
                throw new IllegalArgumentException("事件信封格式错误", ex);
            }
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}ORDER_CREATED",
            consumerGroup = "${mall.event.rocketmq.consumer-group:mall_operation_support_group}_order_created",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class OrderCreatedListener extends BaseListener {
        public OrderCreatedListener(final ObjectMapper objectMapper, final CoreEventDispatchService dispatchService,
                final EventConsumeRecordMapper mapper, final EventRuntimeMetrics metrics,
                @Value("${mall.event.rocketmq.consumer-group:mall_operation_support_group}") final String group) {
            super("ORDER_CREATED", objectMapper, dispatchService, mapper, metrics, group);
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}PAYMENT_SUCCESS",
            consumerGroup = "${mall.event.rocketmq.consumer-group:mall_operation_support_group}_payment_success",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class PaymentSuccessListener extends BaseListener {
        public PaymentSuccessListener(final ObjectMapper objectMapper, final CoreEventDispatchService dispatchService,
                final EventConsumeRecordMapper mapper, final EventRuntimeMetrics metrics,
                @Value("${mall.event.rocketmq.consumer-group:mall_operation_support_group}") final String group) {
            super("PAYMENT_SUCCESS", objectMapper, dispatchService, mapper, metrics, group);
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}ORDER_PAY_TIMEOUT",
            consumerGroup = "${mall.event.rocketmq.consumer-group:mall_operation_support_group}_order_pay_timeout",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class OrderPayTimeoutListener extends BaseListener {
        public OrderPayTimeoutListener(final ObjectMapper objectMapper,
                final CoreEventDispatchService dispatchService, final EventConsumeRecordMapper mapper,
                final EventRuntimeMetrics metrics,
                @Value("${mall.event.rocketmq.consumer-group:mall_operation_support_group}") final String group) {
            super("ORDER_PAY_TIMEOUT", objectMapper, dispatchService, mapper, metrics, group);
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}SALE_PERIOD_CLOSED",
            consumerGroup = "${mall.event.rocketmq.consumer-group:mall_operation_support_group}_sale_period_closed",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class SalePeriodClosedListener extends BaseListener {
        public SalePeriodClosedListener(final ObjectMapper objectMapper,
                final CoreEventDispatchService dispatchService, final EventConsumeRecordMapper mapper,
                final EventRuntimeMetrics metrics,
                @Value("${mall.event.rocketmq.consumer-group:mall_operation_support_group}") final String group) {
            super("SALE_PERIOD_CLOSED", objectMapper, dispatchService, mapper, metrics, group);
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}OUTBOUND_COMPLETED",
            consumerGroup = "${mall.event.rocketmq.consumer-group:mall_operation_support_group}_outbound_completed",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class OutboundCompletedListener extends BaseListener {
        public OutboundCompletedListener(final ObjectMapper objectMapper,
                final CoreEventDispatchService dispatchService, final EventConsumeRecordMapper mapper,
                final EventRuntimeMetrics metrics,
                @Value("${mall.event.rocketmq.consumer-group:mall_operation_support_group}") final String group) {
            super("OUTBOUND_COMPLETED", objectMapper, dispatchService, mapper, metrics, group);
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}AFTERSALE_APPROVED",
            consumerGroup = "${mall.event.rocketmq.consumer-group:mall_operation_support_group}_aftersale_approved",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class AfterSaleApprovedListener extends BaseListener {
        public AfterSaleApprovedListener(final ObjectMapper objectMapper,
                final CoreEventDispatchService dispatchService, final EventConsumeRecordMapper mapper,
                final EventRuntimeMetrics metrics,
                @Value("${mall.event.rocketmq.consumer-group:mall_operation_support_group}") final String group) {
            super("AFTERSALE_APPROVED", objectMapper, dispatchService, mapper, metrics, group);
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}ORDER_COMPLETED",
            consumerGroup = "${mall.event.rocketmq.consumer-group:mall_operation_support_group}_order_completed",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class OrderCompletedListener extends BaseListener {
        public OrderCompletedListener(final ObjectMapper objectMapper,
                final CoreEventDispatchService dispatchService, final EventConsumeRecordMapper mapper,
                final EventRuntimeMetrics metrics,
                @Value("${mall.event.rocketmq.consumer-group:mall_operation_support_group}") final String group) {
            super("ORDER_COMPLETED", objectMapper, dispatchService, mapper, metrics, group);
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(
            topic = "${mall.event.rocketmq.topic-prefix:MALL_}ORDER_ITEM_AFTERSALE_RESERVATION_CONFIRM",
            consumerGroup = "${mall.event.rocketmq.consumer-group:mall_operation_support_group}"
                    + "_order_item_aftersale_reservation_confirm",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class ReservationConfirmListener extends BaseListener {
        public ReservationConfirmListener(final ObjectMapper objectMapper,
                final CoreEventDispatchService dispatchService, final EventConsumeRecordMapper mapper,
                final EventRuntimeMetrics metrics,
                @Value("${mall.event.rocketmq.consumer-group:mall_operation_support_group}") final String group) {
            super(TradeAfterSaleCommandHandler.RESERVATION_CONFIRM,
                    objectMapper, dispatchService, mapper, metrics, group);
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(
            topic = "${mall.event.rocketmq.topic-prefix:MALL_}ORDER_ITEM_AFTERSALE_RESERVATION_RELEASE",
            consumerGroup = "${mall.event.rocketmq.consumer-group:mall_operation_support_group}"
                    + "_order_item_aftersale_reservation_release",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class ReservationReleaseListener extends BaseListener {
        public ReservationReleaseListener(final ObjectMapper objectMapper,
                final CoreEventDispatchService dispatchService, final EventConsumeRecordMapper mapper,
                final EventRuntimeMetrics metrics,
                @Value("${mall.event.rocketmq.consumer-group:mall_operation_support_group}") final String group) {
            super(TradeAfterSaleCommandHandler.RESERVATION_RELEASE,
                    objectMapper, dispatchService, mapper, metrics, group);
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}REFUND_SUCCESS",
            consumerGroup = "${mall.event.rocketmq.consumer-group:mall_operation_support_group}_refund_success",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class RefundSuccessListener extends BaseListener {
        public RefundSuccessListener(final ObjectMapper objectMapper,
                final CoreEventDispatchService dispatchService, final EventConsumeRecordMapper mapper,
                final EventRuntimeMetrics metrics,
                @Value("${mall.event.rocketmq.consumer-group:mall_operation_support_group}") final String group) {
            super(TradeAfterSaleCommandHandler.REFUND_SUCCESS,
                    objectMapper, dispatchService, mapper, metrics, group);
        }
    }

    @Component
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
    @RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}OPERATION_AUDIT",
            consumerGroup = "${mall.event.rocketmq.consumer-group:mall_operation_support_group}_operation_audit",
            consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
    public static final class OperationAuditListener extends BaseListener {
        public OperationAuditListener(final ObjectMapper objectMapper,
                final CoreEventDispatchService dispatchService, final EventConsumeRecordMapper mapper,
                final EventRuntimeMetrics metrics,
                @Value("${mall.event.rocketmq.consumer-group:mall_operation_support_group}") final String group) {
            super("OPERATION_AUDIT", objectMapper, dispatchService, mapper, metrics, group);
        }
    }
}
