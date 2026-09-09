package com.mall.operation.mq;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mall.api.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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
        final RecordingEventRuntimeMetrics metrics = new RecordingEventRuntimeMetrics();
        final MallEventConsumer consumer = new MallEventConsumer(e -> {
            calls.incrementAndGet();
            throw new IllegalStateException("downstream unavailable");
        }, metrics);

        assertFalse(consumer.consume(event));
        assertFalse(consumer.consume(event));
        assertFalse(consumer.consume(event));

        assertEquals(3, calls.get());
        assertEquals(MallEventConsumer.ConsumeStatus.DEAD_LETTER, consumer.statusOf(event));
        assertEquals(3, metrics.consumerRetries.get());
        assertEquals(1, metrics.deadLetters.get());
    }

    @Test
    void consume_whenSameKeyIsStillProcessing_rejectsConcurrentDuplicate() throws Exception {
        final AtomicInteger calls = new AtomicInteger();
        final CountDownLatch handlerEntered = new CountDownLatch(1);
        final CountDownLatch releaseHandler = new CountDownLatch(1);
        final MallEventConsumer consumer = new MallEventConsumer(e -> {
            if (calls.incrementAndGet() == 1) {
                handlerEntered.countDown();
                try {
                    releaseHandler.await(5, TimeUnit.SECONDS);
                } catch (final InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("handler interrupted", ex);
                }
            }
        });
        final ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            final Future<Boolean> first = executor.submit(() -> consumer.consume(event));
            assertTrue(handlerEntered.await(5, TimeUnit.SECONDS));

            assertFalse(consumer.consume(event));
            releaseHandler.countDown();

            assertTrue(first.get(5, TimeUnit.SECONDS));
            assertEquals(1, calls.get());
        } finally {
            releaseHandler.countDown();
            executor.shutdownNow();
        }
    }

    private static final class RecordingEventRuntimeMetrics implements EventRuntimeMetrics {
        private final AtomicInteger consumerRetries = new AtomicInteger();
        private final AtomicInteger deadLetters = new AtomicInteger();

        @Override
        public void observePendingBacklog(final long count) { }
        @Override
        public void recordPublishFailure(final com.mall.common.event.EventEnvelope event) { }
        @Override
        public void recordConsumerRetry(final com.mall.common.event.EventEnvelope event) {
            consumerRetries.incrementAndGet();
        }
        @Override
        public void recordDeadLetter(final com.mall.common.event.EventEnvelope event) {
            deadLetters.incrementAndGet();
        }
        @Override
        public void recordEventLatency(final com.mall.common.event.EventEnvelope event,
                final LocalDateTime completedAt) { }
    }
}
