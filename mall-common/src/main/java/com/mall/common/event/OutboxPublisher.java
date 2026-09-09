package com.mall.common.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.time.Duration;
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
    private final EventRuntimeMetrics metrics;
    private final String producerService;
    private final String leaseOwner;
    private final Duration leaseDuration;

    public OutboxPublisher(final String producerService, final OutboxEventMapper mapper,
            final EventTransport transport) {
        this(producerService, mapper, transport, new ObjectMapper().findAndRegisterModules(), EventRuntimeMetrics.noop());
    }

    public OutboxPublisher(final String producerService, final OutboxEventMapper mapper, final EventTransport transport,
            final ObjectMapper objectMapper) {
        this(producerService, mapper, transport, objectMapper, EventRuntimeMetrics.noop());
    }

    public OutboxPublisher(final String producerService, final OutboxEventMapper mapper, final EventTransport transport,
            final ObjectMapper objectMapper, final EventRuntimeMetrics metrics) {
        this(producerService, mapper, transport, objectMapper, metrics, UUID.randomUUID().toString(), Duration.ofMinutes(1));
    }

    OutboxPublisher(final String producerService, final OutboxEventMapper mapper, final EventTransport transport,
            final ObjectMapper objectMapper, final EventRuntimeMetrics metrics,
            final String leaseOwner, final Duration leaseDuration) {
        if (producerService == null || producerService.isBlank()) {
            throw new IllegalArgumentException("Outbox producerService must be explicitly configured");
        }
        this.producerService = producerService;
        this.mapper = mapper;
        this.transport = transport;
        this.objectMapper = objectMapper;
        this.metrics = metrics == null ? EventRuntimeMetrics.noop() : metrics;
        this.leaseOwner = leaseOwner;
        this.leaseDuration = leaseDuration;
    }

    public OutboxEvent enqueue(final EventEnvelope event) {
        final OutboxEvent row = new OutboxEvent();
        row.setMsgId(defaultValue(event.getMsgId(), UUID.randomUUID().toString()));
        row.setTraceId(event.getTraceId());
        row.setProducerService(producerService);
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
            final OutboxEvent existing = mapper.findByBizKey(producerService,
                    row.getBizKey(), row.getEventType(), row.getEventVersion());
            if (existing != null) {
                return existing;
            }
            throw duplicate;
        }
    }

    public int publishPending(final LocalDateTime now, final int limit) {
        metrics.observePendingBacklog(mapper.countPending(producerService));
        final List<OutboxEvent> events = mapper.selectClaimable(producerService, now, limit);
        int published = 0;
        for (final OutboxEvent row : events) {
            if (mapper.claim(producerService, row.getId(), leaseOwner, now.plus(leaseDuration), now) != 1) {
                continue;
            }
            row.setStatus(OutboxEvent.Status.PROCESSING.name());
            row.setLeaseOwner(leaseOwner);
            row.setLeaseUntil(now.plus(leaseDuration));
            final EventEnvelope envelope = toEnvelope(row);
            try {
                transport.send(envelope);
                row.setStatus(OutboxEvent.Status.PUBLISHED.name());
                row.setPublishedAt(now);
                row.setLastError(null);
                row.setLeaseOwner(null);
                row.setLeaseUntil(null);
                if (mapper.markPublished(producerService, row.getId(), leaseOwner, now) == 1) {
                    metrics.recordEventLatency(envelope, now);
                    published++;
                }
            } catch (final RuntimeException ex) {
                final int retryCount = (row.getRetryCount() == null ? 0 : row.getRetryCount()) + 1;
                row.setRetryCount(retryCount);
                row.setLastError(ex.getMessage());
                metrics.recordPublishFailure(envelope);
                if (retryCount >= 3) {
                    row.setStatus(OutboxEvent.Status.DEAD_LETTER.name());
                    row.setNextRetryAt(null);
                    if (mapper.markDeadLetter(producerService, row.getId(), leaseOwner,
                            retryCount, ex.getMessage(), now) == 1) {
                        metrics.recordDeadLetter(envelope);
                    }
                } else {
                    row.setStatus(OutboxEvent.Status.PENDING.name());
                    row.setNextRetryAt(now.plusSeconds(retryDelaySeconds(retryCount)));
                    mapper.reschedule(producerService, row.getId(), leaseOwner, retryCount,
                            row.getNextRetryAt(), ex.getMessage(), now);
                }
                row.setLeaseOwner(null);
                row.setLeaseUntil(null);
            }
            row.setUpdateTime(now);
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
