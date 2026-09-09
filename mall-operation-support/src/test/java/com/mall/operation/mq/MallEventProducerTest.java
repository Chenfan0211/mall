package com.mall.operation.mq;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mall.api.event.EventEnvelope;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class MallEventProducerTest {

    @Test
    void defaultProducer_withoutTransport_failsInsteadOfDroppingEvent() {
        final MallEventProducer producer = new MallEventProducer();
        final EventEnvelope event = new EventEnvelope("m1", "t1", "b1", "ORDER_CREATED", 1,
                LocalDateTime.now(), "{}");
        assertThrows(IllegalStateException.class, () -> producer.send(event));
    }

    @Test
    void topicOf_appliesConfiguredPrefixToCoreEventMapping() {
        final MallEventProducer producer = new MallEventProducer("GRAY_", (topic, event) -> { });

        assertEquals("GRAY_ORDER_CREATED", producer.topicOf("ORDER_CREATED"));
        assertEquals("GRAY_ORDER_ITEM_AFTERSALE_RESERVATION_CONFIRM",
                producer.topicOf("ORDER_ITEM_AFTERSALE_RESERVATION_CONFIRM"));
        assertEquals("GRAY_ORDER_ITEM_AFTERSALE_RESERVATION_RELEASE",
                producer.topicOf("ORDER_ITEM_AFTERSALE_RESERVATION_RELEASE"));
        assertEquals("GRAY_REFUND_SUCCESS", producer.topicOf("REFUND_SUCCESS"));
        assertEquals("GRAY_INVENTORY_LOCK_REQUESTED", producer.topicOf("INVENTORY_LOCK_REQUESTED"));
        assertEquals("GRAY_INVENTORY_LOCKED", producer.topicOf("INVENTORY_LOCKED"));
        assertEquals("GRAY_INVENTORY_LOCK_FAILED", producer.topicOf("INVENTORY_LOCK_FAILED"));
        assertEquals("GRAY_FULFILLMENT_REQUIRED", producer.topicOf("FULFILLMENT_REQUIRED"));
    }

    @Test
    void topicOf_supportsSupplierDomainEventsWithoutDeadLettering() {
        final MallEventProducer producer = new MallEventProducer("MALL_", (topic, event) -> { });

        assertEquals("MALL_PURCHASE_CONFIRMED", producer.topicOf("PURCHASE_CONFIRMED"));
        assertEquals("MALL_DELIVERY_SUBMITTED", producer.topicOf("DELIVERY_SUBMITTED"));
        assertEquals("MALL_INBOUND_RECEIVED", producer.topicOf("INBOUND_RECEIVED"));
    }

    @Test
    void topicOf_supportsStationExceptionAuditEvent() {
        final MallEventProducer producer = new MallEventProducer("MALL_", (topic, event) -> { });

        assertEquals("MALL_STATION_EXCEPTION_REPORTED",
                producer.topicOf("STATION_EXCEPTION_REPORTED"));
    }

    @Test
    void topicOf_supportsUnifiedOperationAuditEvent() {
        final MallEventProducer producer = new MallEventProducer("MALL_", (topic, event) -> { });

        assertEquals("MALL_OPERATION_AUDIT", producer.topicOf("OPERATION_AUDIT"));
    }
}
