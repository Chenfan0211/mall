package com.mall.operation.mq;

import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import java.util.Map;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;

/** RocketMQ 适配边界。真实客户端接入时只需替换 MessageSender。 */
public class MallEventProducer implements OutboxPublisher.EventTransport {

    @FunctionalInterface
    public interface MessageSender {
        void send(String topic, EventEnvelope event);
    }

    private static final String DEFAULT_TOPIC_PREFIX = "MALL_";
    private static final Map<String, String> TOPIC_SUFFIXES = Map.ofEntries(
            Map.entry("ORDER_CREATED", "ORDER_CREATED"),
            Map.entry("INVENTORY_LOCK_REQUESTED", "INVENTORY_LOCK_REQUESTED"),
            Map.entry("INVENTORY_LOCKED", "INVENTORY_LOCKED"),
            Map.entry("INVENTORY_LOCK_FAILED", "INVENTORY_LOCK_FAILED"),
            Map.entry("PAYMENT_SUCCESS", "PAYMENT_SUCCESS"),
            Map.entry("ORDER_PAY_TIMEOUT", "ORDER_PAY_TIMEOUT"),
            Map.entry("SALE_PERIOD_CLOSED", "SALE_PERIOD_CLOSED"),
            Map.entry("FULFILLMENT_REQUIRED", "FULFILLMENT_REQUIRED"),
            Map.entry("ORDER_ITEM_DELIVERY_BOUND", "ORDER_ITEM_DELIVERY_BOUND"),
            Map.entry("OUTBOUND_COMPLETED", "OUTBOUND_COMPLETED"),
            Map.entry("AFTERSALE_APPROVED", "AFTERSALE_APPROVED"),
            Map.entry("ORDER_ITEM_AFTERSALE_RESERVATION_CONFIRM",
                    "ORDER_ITEM_AFTERSALE_RESERVATION_CONFIRM"),
            Map.entry("ORDER_ITEM_AFTERSALE_RESERVATION_RELEASE",
                    "ORDER_ITEM_AFTERSALE_RESERVATION_RELEASE"),
            Map.entry("REFUND_SUCCESS", "REFUND_SUCCESS"),
            Map.entry("ORDER_COMPLETED", "ORDER_COMPLETED"),
            Map.entry("REFUND_REQUESTED", "REFUND_REQUESTED"),
            Map.entry("INVENTORY_RELEASE_REQUESTED", "INVENTORY_RELEASE_REQUESTED"),
            Map.entry("INVENTORY_SALE_CONFIRM_REQUESTED", "INVENTORY_SALE_CONFIRM_REQUESTED"),
            Map.entry("INVENTORY_RELEASED", "INVENTORY_RELEASED"),
            Map.entry("INVENTORY_SOLD", "INVENTORY_SOLD"),
            Map.entry("PURCHASE_CONFIRMED", "PURCHASE_CONFIRMED"),
            Map.entry("DELIVERY_SUBMITTED", "DELIVERY_SUBMITTED"),
            Map.entry("INBOUND_RECEIVED", "INBOUND_RECEIVED"),
            Map.entry("PURCHASE_SUPPLEMENTED", "PURCHASE_SUPPLEMENTED"),
            Map.entry("PURCHASE_SHORTAGE", "PURCHASE_SHORTAGE"),
            Map.entry("DELIVERY_CREATED", "DELIVERY_CREATED"),
            Map.entry("DELIVERY_ARRIVAL_PROOF", "DELIVERY_ARRIVAL_PROOF"),
            Map.entry("STATION_EXCEPTION_REPORTED", "STATION_EXCEPTION_REPORTED"),
            Map.entry("OPERATION_AUDIT", "OPERATION_AUDIT"),
            Map.entry("MALL_SUPPLIER_PURCHASE_CONFIRMED", "PURCHASE_CONFIRMED"),
            Map.entry("MALL_SUPPLIER_DELIVERY_SUBMITTED", "DELIVERY_SUBMITTED"),
            Map.entry("MALL_SUPPLIER_INBOUND_RECEIVED", "INBOUND_RECEIVED"),
            Map.entry("MALL_SUPPLIER_PURCHASE_SUPPLEMENTED", "PURCHASE_SUPPLEMENTED"),
            Map.entry("MALL_SUPPLIER_PURCHASE_SHORTAGE", "PURCHASE_SHORTAGE"),
            Map.entry("MALL_SUPPLIER_DELIVERY_CREATED", "DELIVERY_CREATED"),
            Map.entry("MALL_SUPPLIER_DELIVERY_ARRIVAL_PROOF", "DELIVERY_ARRIVAL_PROOF"));

    private final MessageSender sender;
    private final String topicPrefix;

    public MallEventProducer() {
        this(DEFAULT_TOPIC_PREFIX, (topic, event) -> {
            throw new IllegalStateException("RocketMQ transport is not configured");
        });
    }

    public MallEventProducer(final RocketMQTemplate rocketMQTemplate) {
        this(DEFAULT_TOPIC_PREFIX, rocketMQTemplate);
    }

    public MallEventProducer(final String topicPrefix, final RocketMQTemplate rocketMQTemplate) {
        this(topicPrefix, (topic, event) -> {
            final Message<EventEnvelope> message = MessageBuilder.withPayload(event)
                    .setHeader("KEYS", event.getBizKey())
                    .setHeader("MESSAGE_ID", event.getMsgId())
                    .build();
            rocketMQTemplate.syncSend(topic, message);
        });
    }

    public MallEventProducer(final MessageSender sender) {
        this(DEFAULT_TOPIC_PREFIX, sender);
    }

    public MallEventProducer(final String topicPrefix, final MessageSender sender) {
        this.sender = sender;
        this.topicPrefix = topicPrefix == null ? DEFAULT_TOPIC_PREFIX : topicPrefix;
    }

    @Override
    public void send(final EventEnvelope event) {
        sender.send(topicOf(event.getEventType()), event);
    }

    public String topicOf(final String eventType) {
        final String suffix = TOPIC_SUFFIXES.get(eventType);
        if (suffix == null) {
            throw new IllegalArgumentException("unsupported mall event type: " + eventType);
        }
        return topicPrefix + suffix;
    }
}
