package com.mall.operation.mq;

import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/** Micrometer 指标适配器；事件公共代码只依赖 EventRuntimeMetrics。 */
public class MicrometerEventRuntimeMetrics implements EventRuntimeMetrics {

    private static final String EVENT_TYPE_TAG = "event.type";
    private final MeterRegistry registry;
    private final AtomicLong pendingBacklog = new AtomicLong();

    public MicrometerEventRuntimeMetrics(final MeterRegistry registry) {
        this.registry = registry;
        Gauge.builder("mall.event.outbox.pending", pendingBacklog, AtomicLong::get)
                .description("Pending outbox events")
                .register(registry);
    }

    @Override
    public void observePendingBacklog(final long count) {
        pendingBacklog.set(count);
    }

    @Override
    public void recordPublishFailure(final EventEnvelope event) {
        registry.counter("mall.event.publish.failures", EVENT_TYPE_TAG, eventType(event)).increment();
    }

    @Override
    public void recordConsumerRetry(final EventEnvelope event) {
        registry.counter("mall.event.consumer.retries", EVENT_TYPE_TAG, eventType(event)).increment();
    }

    @Override
    public void recordDeadLetter(final EventEnvelope event) {
        registry.counter("mall.event.dead.letters", EVENT_TYPE_TAG, eventType(event)).increment();
    }

    @Override
    public void recordEventLatency(final EventEnvelope event, final LocalDateTime completedAt) {
        if (event == null || event.getOccurredAt() == null || completedAt == null) {
            return;
        }
        final long latencyNanos = Math.max(0L, Duration.between(event.getOccurredAt(), completedAt).toNanos());
        registry.timer("mall.event.latency", EVENT_TYPE_TAG, eventType(event))
                .record(latencyNanos, TimeUnit.NANOSECONDS);
    }

    private static String eventType(final EventEnvelope event) {
        return event == null || event.getEventType() == null ? "UNKNOWN" : event.getEventType();
    }
}
