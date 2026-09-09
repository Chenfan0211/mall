package com.mall.settlement;

import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicLong;

/** Settlement 运行时事件指标，名称与 operation-support 保持一致。 */
final class SettlementMicrometerEventRuntimeMetrics implements EventRuntimeMetrics {
    private final Counter publishFailures;
    private final Counter deadLetters;
    private final Counter consumerRetries;
    private final MeterRegistry registry;
    private final AtomicLong pendingBacklog = new AtomicLong();

    SettlementMicrometerEventRuntimeMetrics(final MeterRegistry registry) {
        this.registry = registry;
        Gauge.builder("mall.event.outbox.pending", pendingBacklog, AtomicLong::get)
                .description("Pending outbox events").register(registry);
        this.publishFailures = registry.counter("mall.event.publish.failures", "service", "settlement");
        this.deadLetters = registry.counter("mall.event.deadletters", "service", "settlement");
        this.consumerRetries = registry.counter("mall.event.consume.retries", "service", "settlement");
    }

    @Override public void observePendingBacklog(final long count) {
        pendingBacklog.set(count);
    }
    @Override public void recordPublishFailure(final EventEnvelope event) { publishFailures.increment(); }
    @Override public void recordDeadLetter(final EventEnvelope event) { deadLetters.increment(); }
    @Override public void recordConsumerRetry(final EventEnvelope event) { consumerRetries.increment(); }
    @Override public void recordEventLatency(final EventEnvelope event, final LocalDateTime publishedAt) {
        if (event != null && event.getOccurredAt() != null && publishedAt != null) {
            registry.timer("mall.event.latency", "service", "settlement")
                    .record(Duration.between(event.getOccurredAt(), publishedAt));
        }
    }
}
