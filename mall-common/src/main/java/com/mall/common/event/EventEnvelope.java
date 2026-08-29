package com.mall.common.event;

import java.time.LocalDateTime;

/** 领域事件统一信封，跨服务传递时保持字段稳定。 */
public class EventEnvelope {

    private String msgId;
    private String traceId;
    private String bizKey;
    private String eventType;
    private Integer eventVersion;
    private LocalDateTime occurredAt;
    private Object payload;

    public EventEnvelope() {
    }

    public EventEnvelope(final String msgId, final String traceId, final String bizKey,
            final String eventType, final Integer eventVersion, final LocalDateTime occurredAt,
            final Object payload) {
        this.msgId = msgId;
        this.traceId = traceId;
        this.bizKey = bizKey;
        this.eventType = eventType;
        this.eventVersion = eventVersion;
        this.occurredAt = occurredAt;
        this.payload = payload;
    }

    public String getMsgId() { return msgId; }
    public void setMsgId(final String msgId) { this.msgId = msgId; }
    public String getTraceId() { return traceId; }
    public void setTraceId(final String traceId) { this.traceId = traceId; }
    public String getBizKey() { return bizKey; }
    public void setBizKey(final String bizKey) { this.bizKey = bizKey; }
    public String getEventType() { return eventType; }
    public void setEventType(final String eventType) { this.eventType = eventType; }
    public Integer getEventVersion() { return eventVersion; }
    public void setEventVersion(final Integer eventVersion) { this.eventVersion = eventVersion; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
    public void setOccurredAt(final LocalDateTime occurredAt) { this.occurredAt = occurredAt; }
    public Object getPayload() { return payload; }
    public void setPayload(final Object payload) { this.payload = payload; }
}
