package com.mall.operation.mq;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecord;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.notify.mapper.MsgRecordMapper;
import com.mall.notify.entity.MsgRecord;
import com.mall.notify.service.impl.NotificationEventCommandServiceImpl;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;

class CoreEventListenersTest {

    @Test
    void orderCreatedListener_duplicateDelivery_dispatchesDomainHandlerOnce() {
        final CoreEventDispatchService dispatchService = Mockito.mock(CoreEventDispatchService.class);
        final EventConsumeRecordMapper mapper = statefulMapper(new AtomicReference<>());
        final CoreEventListeners.OrderCreatedListener listener = new CoreEventListeners.OrderCreatedListener(
                new ObjectMapper(), dispatchService, mapper, EventRuntimeMetrics.noop(), "mall_test_group");
        final String message = "{\"msgId\":\"msg-1\",\"bizKey\":\"ORD-1\","
                + "\"eventType\":\"ORDER_CREATED\",\"eventVersion\":1,\"payload\":{\"orderId\":1}}";

        listener.onMessage(message);
        listener.onMessage(message);

        verify(dispatchService, times(1)).handle(any());
    }

    @Test
    void orderCreatedListener_duplicateDelivery_persistsNotificationAuditOnce() {
        @SuppressWarnings("unchecked")
        final ObjectProvider<CoreEventHandler> handlers = Mockito.mock(ObjectProvider.class);
        final MsgRecordMapper messageMapper = Mockito.mock(MsgRecordMapper.class);
        when(messageMapper.insert(any(MsgRecord.class))).thenReturn(1);
        final NotificationCoreEventHandler handler = new NotificationCoreEventHandler(
                new NotificationEventCommandServiceImpl(messageMapper));
        when(handlers.orderedStream()).thenReturn(Stream.of(handler));
        final CoreEventDispatchService dispatchService = new CoreEventDispatchService(handlers);
        final CoreEventListeners.OrderCreatedListener listener = new CoreEventListeners.OrderCreatedListener(
                new ObjectMapper(), dispatchService, statefulMapper(new AtomicReference<>()),
                EventRuntimeMetrics.noop(), "mall_test_group");

        listener.onMessage(orderCreatedMessage());
        listener.onMessage(orderCreatedMessage());

        verify(messageMapper, times(1)).insert(any(MsgRecord.class));
    }

    @Test
    void orderCreatedListener_withoutExplicitDomainHandler_movesConsumeRecordToRetry() {
        @SuppressWarnings("unchecked")
        final ObjectProvider<CoreEventHandler> handlers = Mockito.mock(ObjectProvider.class);
        when(handlers.orderedStream()).thenReturn(Stream.empty());
        final CoreEventDispatchService dispatchService = new CoreEventDispatchService(handlers);
        final AtomicReference<EventConsumeRecord> record = new AtomicReference<>();
        final CoreEventListeners.OrderCreatedListener listener = new CoreEventListeners.OrderCreatedListener(
                new ObjectMapper(), dispatchService, statefulMapper(record),
                EventRuntimeMetrics.noop(), "mall_test_group");

        assertThrows(IllegalStateException.class, () -> listener.onMessage(orderCreatedMessage()));

        assertEquals("RETRY", record.get().getStatus());
        assertEquals(1, record.get().getRetryCount());
    }

    @Test
    void refundSuccessListener_remoteFailureStaysRetryAndRecoveryConsumesSuccessfully() {
        final AtomicInteger calls = new AtomicInteger();
        final CoreEventDispatchService dispatchService = Mockito.mock(CoreEventDispatchService.class);
        doAnswer(invocation -> {
            if (calls.incrementAndGet() == 1) {
                throw new IllegalStateException("mall-trade unavailable");
            }
            return null;
        }).when(dispatchService).handle(any());
        final AtomicReference<EventConsumeRecord> record = new AtomicReference<>();
        final CoreEventListeners.RefundSuccessListener listener = new CoreEventListeners.RefundSuccessListener(
                new ObjectMapper(), dispatchService, statefulMapper(record),
                EventRuntimeMetrics.noop(), "mall_test_group");
        final String message = "{\"msgId\":\"msg-refund-1\",\"bizKey\":\"RF-1\","
                + "\"eventType\":\"REFUND_SUCCESS\",\"eventVersion\":1,"
                + "\"payload\":{\"afterSaleId\":900101,\"orderItemId\":762001,"
                + "\"refundQty\":2,\"refundNo\":\"RF-1\",\"refundAmount\":19.80}}";

        assertThrows(IllegalStateException.class, () -> listener.onMessage(message));
        assertEquals("RETRY", record.get().getStatus());

        listener.onMessage(message);

        assertEquals("SUCCESS", record.get().getStatus());
        verify(dispatchService, times(2)).handle(any());
    }

    @Test
    void orderCreatedListener_activeProcessingLeaseThrowsSoRocketMqRedelivers() {
        final CoreEventDispatchService dispatchService = Mockito.mock(CoreEventDispatchService.class);
        final EventConsumeRecord record = new EventConsumeRecord();
        record.setId(1L);
        record.setConsumerGroup("mall_test_group_order_created");
        record.setEventType("ORDER_CREATED");
        record.setBizKey("ORD-1");
        record.setEventVersion(1);
        record.setStatus("PROCESSING");
        record.setLeaseOwner("active-instance");
        record.setLeaseUntil(java.time.LocalDateTime.now().plusMinutes(1));
        final EventConsumeRecordMapper mapper = Mockito.mock(EventConsumeRecordMapper.class);
        when(mapper.find(any(), any(), any(), any())).thenReturn(record);
        when(mapper.claimAvailable(any(), any(), any(), any(), any(), any(), any())).thenReturn(0);
        final CoreEventListeners.OrderCreatedListener listener = new CoreEventListeners.OrderCreatedListener(
                new ObjectMapper(), dispatchService, mapper, EventRuntimeMetrics.noop(), "mall_test_group");

        assertThrows(IllegalStateException.class, () -> listener.onMessage(orderCreatedMessage()));

        verify(dispatchService, times(0)).handle(any());
    }

    private static String orderCreatedMessage() {
        return "{\"msgId\":\"msg-1\",\"bizKey\":\"ORD-1\","
                + "\"eventType\":\"ORDER_CREATED\",\"eventVersion\":1,\"payload\":{\"orderId\":1}}";
    }

    private static EventConsumeRecordMapper statefulMapper(final AtomicReference<EventConsumeRecord> record) {
        final EventConsumeRecordMapper mapper = Mockito.mock(EventConsumeRecordMapper.class);
        when(mapper.find(any(), any(), any(), any())).thenAnswer(invocation -> record.get());
        doAnswer(invocation -> {
            final EventConsumeRecord inserted = invocation.getArgument(0);
            inserted.setId(1L);
            record.set(inserted);
            return 1;
        }).when(mapper).insert(any(EventConsumeRecord.class));
        when(mapper.claimAvailable(any(), any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            final EventConsumeRecord current = record.get();
            if (current == null || !"RETRY".equals(current.getStatus())) {
                return 0;
            }
            current.setStatus("PROCESSING");
            current.setLeaseOwner(invocation.getArgument(4));
            current.setLeaseUntil(invocation.getArgument(5));
            return 1;
        });
        when(mapper.markClaimSuccess(any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            final EventConsumeRecord current = record.get();
            current.setStatus("SUCCESS");
            current.setLeaseOwner(null);
            current.setLeaseUntil(null);
            return 1;
        });
        when(mapper.markClaimFailure(any(), any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            final EventConsumeRecord current = record.get();
            current.setRetryCount(current.getRetryCount() + 1);
            current.setStatus(current.getRetryCount() >= 3 ? "DEAD_LETTER" : "RETRY");
            current.setLeaseOwner(null);
            current.setLeaseUntil(null);
            return 1;
        });
        return mapper;
    }
}
