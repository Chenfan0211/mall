package com.mall.common.event;

import java.time.LocalDateTime;

/** 事件运行指标边界，公共模块不依赖具体监控实现。 */
public interface EventRuntimeMetrics {

    void observePendingBacklog(long count);

    void recordPublishFailure(EventEnvelope event);

    void recordConsumerRetry(EventEnvelope event);

    void recordDeadLetter(EventEnvelope event);

    void recordEventLatency(EventEnvelope event, LocalDateTime completedAt);

    static EventRuntimeMetrics noop() {
        return NoopHolder.INSTANCE;
    }

    final class NoopHolder {
        private static final EventRuntimeMetrics INSTANCE = new EventRuntimeMetrics() {
            @Override
            public void observePendingBacklog(final long count) { }
            @Override
            public void recordPublishFailure(final EventEnvelope event) { }
            @Override
            public void recordConsumerRetry(final EventEnvelope event) { }
            @Override
            public void recordDeadLetter(final EventEnvelope event) { }
            @Override
            public void recordEventLatency(final EventEnvelope event, final LocalDateTime completedAt) { }
        };

        private NoopHolder() { }
    }
}
