package com.mall.operation.mq;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mall.api.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class MicrometerEventRuntimeMetricsTest {

    @Test
    void recordsAllRequiredRuntimeMeters() {
        final SimpleMeterRegistry registry = new SimpleMeterRegistry();
        final MicrometerEventRuntimeMetrics metrics = new MicrometerEventRuntimeMetrics(registry);
        final LocalDateTime occurredAt = LocalDateTime.of(2026, 8, 30, 0, 0);
        final EventEnvelope event = new EventEnvelope(
                "msg-1", "trace-1", "order-1", "ORDER_CREATED", 1, occurredAt, "{}");

        metrics.observePendingBacklog(7);
        metrics.recordPublishFailure(event);
        metrics.recordConsumerRetry(event);
        metrics.recordDeadLetter(event);
        metrics.recordEventLatency(event, occurredAt.plusSeconds(2));

        assertEquals(7.0, registry.get("mall.event.outbox.pending").gauge().value());
        assertEquals(1.0, registry.get("mall.event.publish.failures").counter().count());
        assertEquals(1.0, registry.get("mall.event.consumer.retries").counter().count());
        assertEquals(1.0, registry.get("mall.event.dead.letters").counter().count());
        assertEquals(2.0, registry.get("mall.event.latency").timer().totalTime(TimeUnit.SECONDS));
    }

    @Test
    void noopMetrics_acceptsSignalsWithoutRegistry() {
        final EventEnvelope event = new EventEnvelope();
        assertDoesNotThrow(() -> {
            EventRuntimeMetrics.noop().observePendingBacklog(0);
            EventRuntimeMetrics.noop().recordPublishFailure(event);
            EventRuntimeMetrics.noop().recordConsumerRetry(event);
            EventRuntimeMetrics.noop().recordDeadLetter(event);
            EventRuntimeMetrics.noop().recordEventLatency(event, LocalDateTime.now());
        });
    }
}
