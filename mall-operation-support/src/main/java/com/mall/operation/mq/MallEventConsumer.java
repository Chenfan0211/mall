package com.mall.operation.mq;

import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventConsumeRecord;
import com.mall.common.event.EventConsumeRecordMapper;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 事件消费幂等和重试边界；生产环境可注入数据库 ConsumeRecordStore。 */
public class MallEventConsumer {

    public enum ConsumeStatus { PROCESSING, SUCCESS, DEAD_LETTER }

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

    private final EventHandler handler;
    private final ConsumeRecordStore store;

    public MallEventConsumer(final EventHandler handler) {
        this(handler, new InMemoryConsumeRecordStore());
    }

    public MallEventConsumer(final EventHandler handler, final ConsumeRecordStore store) {
        this.handler = handler;
        this.store = store;
    }

    public MallEventConsumer(final EventHandler handler, final EventConsumeRecordMapper mapper,
            final String consumerGroup) {
        this(handler, new MybatisConsumeRecordStore(mapper, consumerGroup));
    }

    public boolean consume(final EventEnvelope event) {
        final String key = keyOf(event);
        if (!store.tryStart(key, event)) {
            return false;
        }
        try {
            handler.handle(event);
            store.markSuccess(key);
            return true;
        } catch (final RuntimeException ex) {
            final int attempts = store.markFailure(key, ex.getMessage());
            if (attempts >= 3) {
                store.markDeadLetter(key, ex.getMessage());
            }
            return false;
        }
    }

    public ConsumeStatus statusOf(final EventEnvelope event) {
        return store.status(keyOf(event));
    }

    private static String keyOf(final EventEnvelope event) {
        return String.join("|", nullToEmpty(event.getBizKey()), nullToEmpty(event.getEventType()),
                String.valueOf(event.getEventVersion() == null ? 1 : event.getEventVersion()));
    }

    private static String nullToEmpty(final String value) { return value == null ? "" : value; }

    private static final class InMemoryConsumeRecordStore implements ConsumeRecordStore {
        private final Map<String, Record> records = new ConcurrentHashMap<>();

        @Override
        public boolean tryStart(final String key, final EventEnvelope event) {
            final Record record = records.computeIfAbsent(key, ignored -> new Record());
            synchronized (record) {
                if (record.status == ConsumeStatus.SUCCESS || record.status == ConsumeStatus.DEAD_LETTER) {
                    return false;
                }
                record.status = ConsumeStatus.PROCESSING;
                return true;
            }
        }

        @Override
        public void markSuccess(final String key) {
            final Record record = records.get(key);
            synchronized (record) { record.status = ConsumeStatus.SUCCESS; record.updatedAt = LocalDateTime.now(); }
        }

        @Override
        public int markFailure(final String key, final String error) {
            final Record record = records.get(key);
            synchronized (record) {
                record.retryCount++;
                record.status = ConsumeStatus.PROCESSING;
                record.error = error;
                record.updatedAt = LocalDateTime.now();
                return record.retryCount;
            }
        }

        @Override
        public void markDeadLetter(final String key, final String error) {
            final Record record = records.get(key);
            synchronized (record) { record.status = ConsumeStatus.DEAD_LETTER; record.error = error; }
        }

        @Override
        public ConsumeStatus status(final String key) {
            final Record record = records.get(key);
            return record == null ? null : record.status;
        }

        private static final class Record {
            private ConsumeStatus status;
            private int retryCount;
            private String error;
            private LocalDateTime updatedAt;
        }
    }

    private static final class MybatisConsumeRecordStore implements ConsumeRecordStore {
        private final EventConsumeRecordMapper mapper;
        private final String consumerGroup;

        private MybatisConsumeRecordStore(final EventConsumeRecordMapper mapper, final String consumerGroup) {
            this.mapper = mapper;
            this.consumerGroup = consumerGroup;
        }

        @Override
        public boolean tryStart(final String key, final EventEnvelope event) {
            final Integer version = event.getEventVersion() == null ? 1 : event.getEventVersion();
            EventConsumeRecord row = mapper.find(consumerGroup, event.getEventType(), event.getBizKey(), version);
            if (row != null) {
                return !"SUCCESS".equals(row.getStatus()) && !"DEAD_LETTER".equals(row.getStatus());
            }
            row = new EventConsumeRecord();
            row.setConsumerGroup(consumerGroup);
            row.setEventType(event.getEventType());
            row.setBizKey(event.getBizKey());
            row.setEventVersion(version);
            row.setMsgId(event.getMsgId());
            row.setStatus(ConsumeStatus.PROCESSING.name());
            row.setRetryCount(0);
            try {
                mapper.insert(row);
                return true;
            } catch (final RuntimeException duplicate) {
                final EventConsumeRecord existing =
                        mapper.find(consumerGroup, event.getEventType(), event.getBizKey(), version);
                return existing != null && !"SUCCESS".equals(existing.getStatus())
                        && !"DEAD_LETTER".equals(existing.getStatus());
            }
        }

        @Override
        public void markSuccess(final String key) {
            final EventConsumeRecord row = findByKey(key);
            if (row != null) {
                row.setStatus(ConsumeStatus.SUCCESS.name());
                row.setConsumedAt(LocalDateTime.now());
                mapper.updateById(row);
            }
        }

        @Override
        public int markFailure(final String key, final String error) {
            final EventConsumeRecord row = findByKey(key);
            if (row == null) return 0;
            final int count = (row.getRetryCount() == null ? 0 : row.getRetryCount()) + 1;
            row.setRetryCount(count);
            row.setLastError(error);
            mapper.updateById(row);
            return count;
        }

        @Override
        public void markDeadLetter(final String key, final String error) {
            final EventConsumeRecord row = findByKey(key);
            if (row != null) {
                row.setStatus(ConsumeStatus.DEAD_LETTER.name());
                row.setLastError(error);
                mapper.updateById(row);
            }
        }

        @Override
        public ConsumeStatus status(final String key) {
            final EventConsumeRecord row = findByKey(key);
            return row == null || row.getStatus() == null ? null : ConsumeStatus.valueOf(row.getStatus());
        }

        private EventConsumeRecord findByKey(final String key) {
            final String[] values = key.split("\\|", -1);
            if (values.length != 3) return null;
            return mapper.find(consumerGroup, values[1], values[0], Integer.valueOf(values[2]));
        }
    }
}
