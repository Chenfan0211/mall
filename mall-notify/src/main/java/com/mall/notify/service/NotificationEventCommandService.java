package com.mall.notify.service;

import com.mall.common.event.EventEnvelope;

/** 将可审计的核心事件记录为内部通知消息。 */
public interface NotificationEventCommandService {

    boolean supports(String eventType);

    void recordEvent(EventEnvelope event);
}
