package com.mall.operation.mq;

import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;

/** 兼容运行模块 API，实际消费状态协调统一由 mall-common 提供。 */
public class MallEventConsumer {

    public enum ConsumeStatus { PROCESSING, RETRY, SUCCESS, DEAD_LETTER }

    @FunctionalInterface
    public interface EventHandler {
        void handle(EventEnvelope event);
    }

    public interface ConsumeRecordStore {
        boolean tryStart(String key, EventEnvelope event);
        void markSuccess(String key);
        int markFailure(String key, String error);
        void markDeadLetter(String key, String error);
        ConsumeStatus status(String key);
    }

    private final EventConsumerCoordinator delegate;

    public MallEventConsumer(final EventHandler handler) {
        this.delegate = new EventConsumerCoordinator(handler::handle);
    }

    public MallEventConsumer(final EventHandler handler, final EventRuntimeMetrics metrics) {
        this.delegate = new EventConsumerCoordinator(handler::handle, metrics);
    }

    public MallEventConsumer(final EventHandler handler, final ConsumeRecordStore store) {
        this(handler, store, EventRuntimeMetrics.noop());
    }

    public MallEventConsumer(final EventHandler handler, final ConsumeRecordStore store,
            final EventRuntimeMetrics metrics) {
        this.delegate = new EventConsumerCoordinator(handler::handle, new StoreAdapter(store), metrics);
    }

    public MallEventConsumer(final EventHandler handler, final EventConsumeRecordMapper mapper,
            final String consumerGroup) {
        this(handler, mapper, consumerGroup, EventRuntimeMetrics.noop());
    }

    public MallEventConsumer(final EventHandler handler, final EventConsumeRecordMapper mapper,
            final String consumerGroup, final EventRuntimeMetrics metrics) {
        this.delegate = new EventConsumerCoordinator(handler::handle, mapper, consumerGroup, metrics);
    }

    public boolean consume(final EventEnvelope event) {
        return delegate.consume(event);
    }

    public ConsumeStatus statusOf(final EventEnvelope event) {
        final EventConsumerCoordinator.Status status = delegate.statusOf(event);
        return status == null ? null : ConsumeStatus.valueOf(status.name());
    }

    private static final class StoreAdapter implements EventConsumerCoordinator.ConsumeRecordStore {
        private final ConsumeRecordStore delegate;

        private StoreAdapter(final ConsumeRecordStore delegate) {
            this.delegate = delegate;
        }

        @Override
        public boolean tryStart(final String key, final EventEnvelope event) {
            return delegate.tryStart(key, event);
        }

        @Override
        public void markSuccess(final String key) {
            delegate.markSuccess(key);
        }

        @Override
        public int markFailure(final String key, final String error) {
            return delegate.markFailure(key, error);
        }

        @Override
        public void markDeadLetter(final String key, final String error) {
            delegate.markDeadLetter(key, error);
        }

        @Override
        public EventConsumerCoordinator.Status status(final String key) {
            final ConsumeStatus status = delegate.status(key);
            return status == null ? null : EventConsumerCoordinator.Status.valueOf(status.name());
        }
    }
}
