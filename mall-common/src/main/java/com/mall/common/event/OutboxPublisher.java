package com.mall.common.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Outbox 写入和投递协调器。发送失败只更新重试信息，绝不删除事件。 */
public class OutboxPublisher {

    @FunctionalInterface
    public interface EventTransport {
        void send(EventEnvelope event);
    }

    private final OutboxEventMapper mapper;
    private final EventTransport transport;
    private final ObjectMapper objectMapper;

    public OutboxPublisher(final OutboxEventMapper mapper, final EventTransport transport) {
        this(mapper, transport, new ObjectMapper().findAndRegisterModules());
    }

    public OutboxPublisher(final OutboxEventMapper mapper, final EventTransport transport,
            final ObjectMapper objectMapper) {
        this.mapper = mapper;
        this.transport = transport;
        this.objectMapper = objectMapper;
    }

    public OutboxEvent enqueue(final EventEnvelope event) {
        final OutboxEvent row = new OutboxEvent();
        row.setMsgId(defaultValue(event.getMsgId(), UUID.randomUUID().toString()));
        row.setTraceId(event.getTraceId());
        row.setBizKey(event.getBizKey());
        row.setEventType(event.getEventType());
        row.setEventVersion(event.getEventVersion() == null ? 1 : event.getEventVersion());
        row.setOccurredAt(event.getOccurredAt() == null ? LocalDateTime.now() : event.getOccurredAt());
        row.setPayload(toJson(event.getPayload()));
        row.setStatus(OutboxEvent.Status.PENDING.name());
        row.setRetryCount(0);
        row.setCreateTime(LocalDateTime.now());
        row.setUpdateTime(row.getCreateTime());
        try {
            mapper.insert(row);
            return row;
        } catch (final RuntimeException duplicate) {
            final OutboxEvent existing = mapper.findByBizKey(row.getBizKey(), row.getEventType(), row.getEventVersion());
            if (existing != null) {
                return existing;
            }
            throw duplicate;
        }
    }

    public int publishPending(final LocalDateTime now, final int limit) {
        final List<OutboxEvent> events = mapper.selectPending(now, limit);
        int published = 0;
        for (final OutboxEvent row : events) {
            try {
                transport.send(toEnvelope(row));
                row.setStatus(OutboxEvent.Status.PUBLISHED.name());
                row.setPublishedAt(now);
                row.setLastError(null);
                published++;
            } catch (final RuntimeException ex) {
                row.setStatus(OutboxEvent.Status.PENDING.name());
                row.setRetryCount((row.getRetryCount() == null ? 0 : row.getRetryCount()) + 1);
                row.setNextRetryAt(now.plusSeconds(retryDelaySeconds(row.getRetryCount())));
                row.setLastError(ex.getMessage());
            }
            row.setUpdateTime(now);
            mapper.updateById(row);
        }
        return published;
    }

    public int publishPending(final int limit) {
        return publishPending(LocalDateTime.now(), limit);
    }

    private EventEnvelope toEnvelope(final OutboxEvent row) {
        return new EventEnvelope(row.getMsgId(), row.getTraceId(), row.getBizKey(), row.getEventType(),
                row.getEventVersion(), row.getOccurredAt(), row.getPayload());
    }

    private String toJson(final Object payload) {
        if (payload == null || payload instanceof String) {
            return payload == null ? null : (String) payload;
        }
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (final JsonProcessingException ex) {
            throw new IllegalArgumentException("event payload cannot be serialized", ex);
        }
    }

    private static long retryDelaySeconds(final int retryCount) {
        return Math.min(300L, 1L << Math.min(retryCount, 8));
    }

    private static String defaultValue(final String value, final String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
