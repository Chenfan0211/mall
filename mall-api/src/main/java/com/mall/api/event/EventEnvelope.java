package com.mall.api.event;

import java.time.LocalDateTime;

/** 对外暴露的事件契约入口，实际字段定义复用 common，避免模块循环依赖。 */
public class EventEnvelope extends com.mall.common.event.EventEnvelope {

    public EventEnvelope() {
        super();
    }

    public EventEnvelope(final String msgId, final String traceId, final String bizKey,
            final String eventType, final Integer eventVersion, final LocalDateTime occurredAt,
            final Object payload) {
        super(msgId, traceId, bizKey, eventType, eventVersion, occurredAt, payload);
    }
}
