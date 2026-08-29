package com.mall.operation.mq;

import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import java.util.Map;

/** RocketMQ 适配边界。真实客户端接入时只需替换 MessageSender。 */
public class MallEventProducer implements OutboxPublisher.EventTransport {

    @FunctionalInterface
    public interface MessageSender {
        void send(String topic, EventEnvelope event);
    }

    private static final Map<String, String> TOPICS = Map.ofEntries(
            Map.entry("ORDER_CREATED", "MALL_ORDER_CREATED"),
            Map.entry("PAYMENT_SUCCESS", "MALL_PAYMENT_SUCCESS"),
            Map.entry("ORDER_PAY_TIMEOUT", "MALL_ORDER_PAY_TIMEOUT"),
            Map.entry("SALE_PERIOD_CLOSED", "MALL_SALE_PERIOD_CLOSED"),
            Map.entry("OUTBOUND_COMPLETED", "MALL_OUTBOUND_COMPLETED"),
            Map.entry("AFTERSALE_APPROVED", "MALL_AFTERSALE_APPROVED"),
            Map.entry("REFUND_SUCCESS", "MALL_REFUND_SUCCESS"),
            Map.entry("ORDER_COMPLETED", "MALL_ORDER_COMPLETED"));

    private final MessageSender sender;

    public MallEventProducer() {
        this((topic, event) -> { });
    }

    public MallEventProducer(final MessageSender sender) {
        this.sender = sender;
    }

    @Override
    public void send(final EventEnvelope event) {
        sender.send(topicOf(event.getEventType()), event);
    }

    public String topicOf(final String eventType) {
        final String topic = TOPICS.get(eventType);
        if (topic == null) {
            throw new IllegalArgumentException("unsupported mall event type: " + eventType);
        }
        return topic;
    }
}
