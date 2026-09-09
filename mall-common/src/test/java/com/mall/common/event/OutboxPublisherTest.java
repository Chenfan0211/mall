package com.mall.common.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class OutboxPublisherTest {
    @Test
    void publishersOnlyClaimTheirOwnProducerService() {
        OutboxEventMapper mapper = org.mockito.Mockito.mock(OutboxEventMapper.class);
        OutboxPublisher.EventTransport trade = org.mockito.Mockito.mock(OutboxPublisher.EventTransport.class);
        OutboxPublisher.EventTransport wms = org.mockito.Mockito.mock(OutboxPublisher.EventTransport.class);
        LocalDateTime now = LocalDateTime.of(2026, 9, 8, 10, 0);
        OutboxEvent event = outbox("msg-trade", "mall-trade", now, 0);
        when(mapper.selectClaimable("mall-trade", now, 10)).thenReturn(List.of(event));
        when(mapper.selectClaimable("mall-wms", now, 10)).thenReturn(List.of());
        when(mapper.claim(any(), any(), any(), any(), any())).thenReturn(1);
        when(mapper.markPublished(any(), any(), any(), any())).thenReturn(1);
        new OutboxPublisher("mall-trade", mapper, trade).publishPending(now, 10);
        new OutboxPublisher("mall-wms", mapper, wms).publishPending(now, 10);
        verify(trade).send(any());
        verify(wms, never()).send(any());
    }

    @Test
    void leaseAllowsOnlyOnePublisherToSend() {
        OutboxEventMapper mapper = org.mockito.Mockito.mock(OutboxEventMapper.class);
        OutboxPublisher.EventTransport transport = org.mockito.Mockito.mock(OutboxPublisher.EventTransport.class);
        LocalDateTime now = LocalDateTime.of(2026, 9, 8, 10, 0);
        OutboxEvent event = outbox("msg-lease", "mall-trade", now, 0);
        AtomicBoolean claimed = new AtomicBoolean();
        when(mapper.selectClaimable("mall-trade", now, 10)).thenReturn(List.of(event));
        when(mapper.claim(any(), any(), any(), any(), any())).thenAnswer(i -> claimed.compareAndSet(false, true) ? 1 : 0);
        when(mapper.markPublished(any(), any(), any(), any())).thenReturn(1);
        new OutboxPublisher("mall-trade", mapper, transport).publishPending(now, 10);
        new OutboxPublisher("mall-trade", mapper, transport).publishPending(now, 10);
        verify(transport, times(1)).send(any());
        verify(mapper, times(1)).markPublished(any(), any(), any(), any());
    }

    @Test
    void enqueueInsertFailurePropagatesForTransactionRollback() {
        OutboxEventMapper mapper = org.mockito.Mockito.mock(OutboxEventMapper.class);
        OutboxPublisher publisher = new OutboxPublisher("mall-trade", mapper, event -> { });
        doThrow(new IllegalStateException("database unavailable")).when(mapper).insert(any(OutboxEvent.class));
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> publisher.enqueue(new EventEnvelope("msg", "trace", "biz", "ORDER_CREATED", 1,
                        LocalDateTime.now(), "{}")));
        assertEquals("database unavailable", error.getMessage());
    }

    @Test
    void transportFailureReschedulesPendingEvent() {
        OutboxEventMapper mapper = org.mockito.Mockito.mock(OutboxEventMapper.class);
        OutboxPublisher.EventTransport transport = org.mockito.Mockito.mock(OutboxPublisher.EventTransport.class);
        LocalDateTime now = LocalDateTime.of(2026, 9, 8, 10, 0);
        OutboxEvent event = outbox("msg-fail", "mall-trade", now, 0);
        when(mapper.selectClaimable("mall-trade", now, 10)).thenReturn(List.of(event));
        when(mapper.claim(any(), any(), any(), any(), any())).thenReturn(1);
        when(mapper.reschedule(any(), any(), any(), anyInt(), any(), any(), any())).thenReturn(1);
        doThrow(new IllegalStateException("broker unavailable")).when(transport).send(any());
        new OutboxPublisher("mall-trade", mapper, transport).publishPending(now, 10);
        assertEquals(1, event.getRetryCount());
        assertEquals(OutboxEvent.Status.PENDING.name(), event.getStatus());
        verify(mapper).reschedule(any(), any(), any(), anyInt(), any(), any(), any());
    }

    @Test
    void thirdFailureMovesEventToDeadLetter() {
        OutboxEventMapper mapper = org.mockito.Mockito.mock(OutboxEventMapper.class);
        OutboxPublisher.EventTransport transport = org.mockito.Mockito.mock(OutboxPublisher.EventTransport.class);
        LocalDateTime now = LocalDateTime.of(2026, 9, 8, 10, 0);
        OutboxEvent event = outbox("msg-dead", "mall-trade", now, 2);
        when(mapper.selectClaimable("mall-trade", now, 10)).thenReturn(List.of(event));
        when(mapper.claim(any(), any(), any(), any(), any())).thenReturn(1);
        when(mapper.markDeadLetter(any(), any(), any(), anyInt(), any(), any())).thenReturn(1);
        doThrow(new IllegalStateException("broker unavailable")).when(transport).send(any());
        new OutboxPublisher("mall-trade", mapper, transport).publishPending(now, 10);
        assertEquals(3, event.getRetryCount());
        assertEquals(OutboxEvent.Status.DEAD_LETTER.name(), event.getStatus());
        verify(mapper).markDeadLetter(any(), any(), any(), anyInt(), any(), any());
    }

    private static OutboxEvent outbox(String msgId, String producerService, LocalDateTime occurredAt, int retryCount) {
        OutboxEvent event = new OutboxEvent();
        event.setId((long) Math.abs(msgId.hashCode()));
        event.setMsgId(msgId);
        event.setProducerService(producerService);
        event.setTraceId("trace-" + msgId);
        event.setBizKey("biz-" + msgId);
        event.setEventType("ORDER_CREATED");
        event.setEventVersion(1);
        event.setOccurredAt(occurredAt);
        event.setPayload("{}");
        event.setStatus(OutboxEvent.Status.PENDING.name());
        event.setRetryCount(retryCount);
        return event;
    }
}
