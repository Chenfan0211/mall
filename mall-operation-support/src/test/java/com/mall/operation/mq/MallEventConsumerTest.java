package com.mall.operation.mq;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mall.api.event.EventEnvelope;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class MallEventConsumerTest {

    private final EventEnvelope event = new EventEnvelope(
            "msg-1", "trace-1", "order-1", "ORDER_CREATED", 1,
            LocalDateTime.now(), "{}");

    @Test
    void consume_sameBusinessKeyTwice_invokesHandlerOnce() {
        final AtomicInteger calls = new AtomicInteger();
        final MallEventConsumer consumer = new MallEventConsumer(e -> calls.incrementAndGet());

        assertTrue(consumer.consume(event));
        assertFalse(consumer.consume(event));
        assertEquals(1, calls.get());
    }

    @Test
    void consume_whenHandlerFailsThreeTimes_movesToDeadLetter() {
        final AtomicInteger calls = new AtomicInteger();
        final MallEventConsumer consumer = new MallEventConsumer(e -> {
            calls.incrementAndGet();
            throw new IllegalStateException("downstream unavailable");
        });

        assertFalse(consumer.consume(event));
        assertFalse(consumer.consume(event));
        assertFalse(consumer.consume(event));

        assertEquals(3, calls.get());
        assertEquals(MallEventConsumer.ConsumeStatus.DEAD_LETTER, consumer.statusOf(event));
    }
}
