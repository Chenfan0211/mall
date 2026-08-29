package com.mall.common.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class OutboxPublisherTest {

    @Test
    void enqueueAndPublish_whenTransportFails_keepsPendingOutbox() {
        final OutboxEventMapper mapper = org.mockito.Mockito.mock(OutboxEventMapper.class);
        final OutboxPublisher.EventTransport transport = org.mockito.Mockito.mock(OutboxPublisher.EventTransport.class);
        final EventEnvelope envelope = new EventEnvelope(
                "msg-1", "trace-1", "order-1", "ORDER_CREATED", 1,
                LocalDateTime.now(), "{\"orderNo\":\"order-1\"}");
        final OutboxPublisher publisher = new OutboxPublisher(mapper, transport);

        publisher.enqueue(envelope);
        final ArgumentCaptor<OutboxEvent> inserted = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(mapper).insert(inserted.capture());
        final OutboxEvent stored = inserted.getValue();
        assertEquals(OutboxEvent.Status.PENDING.name(), stored.getStatus());
        assertNotNull(stored.getMsgId());

        when(mapper.selectPending(any(), anyInt())).thenReturn(List.of(stored));
        doThrow(new IllegalStateException("broker unavailable")).when(transport).send(any());

        publisher.publishPending(LocalDateTime.now(), 10);

        assertEquals(OutboxEvent.Status.PENDING.name(), stored.getStatus());
        assertEquals(1, stored.getRetryCount());
        verify(mapper).updateById(stored);
    }
}
