package com.mall.common.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 统一事件消费幂等、重试和死信协调器。 */
public class EventConsumerCoordinator {

    private static final Duration PROCESSING_LEASE = Duration.ofMinutes(5);

    public enum Status { PROCESSING, RETRY, SUCCESS, DEAD_LETTER }

    @FunctionalInterface
    public interface EventHandler {
        void handle(EventEnvelope event);
    }

    public interface ConsumeRecordStore {
        boolean tryStart(String key, EventEnvelope event);
        default boolean tryStart(final String key, final EventEnvelope event, final String leaseOwner,
                final LocalDateTime now, final LocalDateTime leaseUntil) {
            return tryStart(key, event);
        }
        void markSuccess(String key);
        default void markSuccess(final String key, final String leaseOwner) {
            markSuccess(key);
        }
        int markFailure(String key, String error);
        default int markFailure(final String key, final String leaseOwner, final String error) {
            return markFailure(key, error);
        }
        void markDeadLetter(String key, String error);
        default void markDeadLetter(final String key, final String leaseOwner, final String error) {
            markDeadLetter(key, error);
        }
        Status status(String key);
    }

    private final EventHandler handler;
    private final ConsumeRecordStore store;
    private final EventRuntimeMetrics metrics;

    public EventConsumerCoordinator(final EventHandler handler) {
        this(handler, new InMemoryConsumeRecordStore(), EventRuntimeMetrics.noop());
    }

    public EventConsumerCoordinator(final EventHandler handler, final EventRuntimeMetrics metrics) {
        this(handler, new InMemoryConsumeRecordStore(), metrics);
    }

    public EventConsumerCoordinator(final EventHandler handler, final ConsumeRecordStore store,
            final EventRuntimeMetrics metrics) {
        this.handler = handler;
        this.store = store;
        this.metrics = metrics == null ? EventRuntimeMetrics.noop() : metrics;
    }

    public EventConsumerCoordinator(final EventHandler handler, final EventConsumeRecordMapper mapper,
            final String consumerGroup, final EventRuntimeMetrics metrics) {
        this(handler, mapper, consumerGroup, metrics, new ObjectMapper().findAndRegisterModules());
    }

    public EventConsumerCoordinator(final EventHandler handler, final EventConsumeRecordMapper mapper,
            final String consumerGroup, final EventRuntimeMetrics metrics, final ObjectMapper objectMapper) {
        this(handler, new MybatisConsumeRecordStore(mapper, consumerGroup, objectMapper), metrics);
    }

    public boolean consume(final EventEnvelope event) {
        final String key = keyOf(event);
        final String leaseOwner = UUID.randomUUID().toString();
        final LocalDateTime now = LocalDateTime.now();
        if (!store.tryStart(key, event, leaseOwner, now, now.plus(PROCESSING_LEASE))) {
            return false;
        }
        try {
            handler.handle(event);
            store.markSuccess(key, leaseOwner);
            return true;
        } catch (final RuntimeException ex) {
            final int attempts = store.markFailure(key, leaseOwner, ex.getMessage());
            metrics.recordConsumerRetry(event);
            if (attempts >= 3) {
                store.markDeadLetter(key, leaseOwner, ex.getMessage());
                metrics.recordDeadLetter(event);
            }
            return false;
        }
    }

    public Status statusOf(final EventEnvelope event) {
        return store.status(keyOf(event));
    }

    private static String keyOf(final EventEnvelope event) {
        return String.join("|", nullToEmpty(event.getBizKey()), nullToEmpty(event.getEventType()),
                String.valueOf(event.getEventVersion() == null ? 1 : event.getEventVersion()));
    }

    private static String nullToEmpty(final String value) {
        return value == null ? "" : value;
    }

    private static final class InMemoryConsumeRecordStore implements ConsumeRecordStore {
        private final Map<String, Record> records = new ConcurrentHashMap<>();

        @Override
        public boolean tryStart(final String key, final EventEnvelope event) {
            final Record record = records.computeIfAbsent(key, ignored -> new Record());
            synchronized (record) {
                if (record.status == Status.SUCCESS || record.status == Status.DEAD_LETTER
                        || record.status == Status.PROCESSING) {
                    return false;
                }
                record.status = Status.PROCESSING;
                return true;
            }
        }

        @Override
        public void markSuccess(final String key) {
            final Record record = records.get(key);
            synchronized (record) {
                record.status = Status.SUCCESS;
            }
        }

        @Override
        public int markFailure(final String key, final String error) {
            final Record record = records.get(key);
            synchronized (record) {
                record.retryCount++;
                record.status = Status.RETRY;
                return record.retryCount;
            }
        }

        @Override
        public void markDeadLetter(final String key, final String error) {
            final Record record = records.get(key);
            synchronized (record) {
                record.status = Status.DEAD_LETTER;
            }
        }

        @Override
        public Status status(final String key) {
            final Record record = records.get(key);
            return record == null ? null : record.status;
        }

        private static final class Record {
            private Status status;
            private int retryCount;
        }
    }

    private static final class MybatisConsumeRecordStore implements ConsumeRecordStore {
        private final EventConsumeRecordMapper mapper;
        private final String consumerGroup;
        private final ObjectMapper objectMapper;

        private MybatisConsumeRecordStore(final EventConsumeRecordMapper mapper, final String consumerGroup,
                final ObjectMapper objectMapper) {
            this.mapper = mapper;
            this.consumerGroup = consumerGroup;
            this.objectMapper = objectMapper;
        }

        @Override
        public boolean tryStart(final String key, final EventEnvelope event) {
            final LocalDateTime now = LocalDateTime.now();
            return tryStart(key, event, UUID.randomUUID().toString(), now, now.plus(PROCESSING_LEASE));
        }

        @Override
        public boolean tryStart(final String key, final EventEnvelope event, final String leaseOwner,
                final LocalDateTime now, final LocalDateTime leaseUntil) {
            final Integer version = event.getEventVersion() == null ? 1 : event.getEventVersion();
            EventConsumeRecord row = mapper.find(consumerGroup, event.getEventType(), event.getBizKey(), version);
            if (row != null) {
                return mapper.claimAvailable(consumerGroup, event.getEventType(), event.getBizKey(), version,
                        leaseOwner, leaseUntil, now) == 1;
            }
            row = new EventConsumeRecord();
            row.setConsumerGroup(consumerGroup);
            row.setEventType(event.getEventType());
            row.setBizKey(event.getBizKey());
            row.setEventVersion(version);
            row.setMsgId(event.getMsgId());
            row.setPayloadJson(serialize(event));
            row.setStatus(Status.PROCESSING.name());
            row.setRetryCount(0);
            row.setLeaseOwner(leaseOwner);
            row.setLeaseUntil(leaseUntil);
            row.setCreateTime(now);
            row.setUpdateTime(now);
            try {
                mapper.insert(row);
                return true;
            } catch (final RuntimeException duplicate) {
                final EventConsumeRecord existing =
                        mapper.find(consumerGroup, event.getEventType(), event.getBizKey(), version);
                return existing != null && mapper.claimAvailable(consumerGroup, event.getEventType(),
                        event.getBizKey(), version, leaseOwner, leaseUntil, now) == 1;
            }
        }

        @Override
        public void markSuccess(final String key) {
            final EventConsumeRecord row = findByKey(key);
            if (row != null && row.getLeaseOwner() != null) {
                markSuccess(key, row.getLeaseOwner());
            }
        }

        @Override
        public void markSuccess(final String key, final String leaseOwner) {
            final String[] values = splitKey(key);
            if (values != null) {
                mapper.markClaimSuccess(consumerGroup, values[1], values[0], Integer.valueOf(values[2]),
                        leaseOwner, LocalDateTime.now());
            }
        }

        @Override
        public int markFailure(final String key, final String error) {
            final EventConsumeRecord row = findByKey(key);
            return row == null || row.getLeaseOwner() == null ? 0 : markFailure(key, row.getLeaseOwner(), error);
        }

        @Override
        public int markFailure(final String key, final String leaseOwner, final String error) {
            final String[] values = splitKey(key);
            if (values == null || mapper.markClaimFailure(consumerGroup, values[1], values[0],
                    Integer.valueOf(values[2]), leaseOwner, error, LocalDateTime.now()) != 1) {
                return 0;
            }
            final EventConsumeRecord row = mapper.find(
                    consumerGroup, values[1], values[0], Integer.valueOf(values[2]));
            return row == null || row.getRetryCount() == null ? 0 : row.getRetryCount();
        }

        @Override
        public void markDeadLetter(final String key, final String error) {
            final EventConsumeRecord row = findByKey(key);
            if (row != null && !Status.DEAD_LETTER.name().equals(row.getStatus())) {
                row.setStatus(Status.DEAD_LETTER.name());
                row.setLastError(error);
                row.setUpdateTime(LocalDateTime.now());
                mapper.updateById(row);
            }
        }

        @Override
        public Status status(final String key) {
            final EventConsumeRecord row = findByKey(key);
            return row == null || row.getStatus() == null ? null : Status.valueOf(row.getStatus());
        }

        private EventConsumeRecord findByKey(final String key) {
            final String[] values = splitKey(key);
            if (values == null) {
                return null;
            }
            return mapper.find(consumerGroup, values[1], values[0], Integer.valueOf(values[2]));
        }

        private static String[] splitKey(final String key) {
            final String[] values = key.split("\\|", -1);
            return values.length == 3 ? values : null;
        }

        private String serialize(final EventEnvelope event) {
            try {
                return objectMapper.writeValueAsString(event);
            } catch (final JsonProcessingException ex) {
                throw new IllegalStateException("事件消费载荷序列化失败", ex);
            }
        }
    }
}
