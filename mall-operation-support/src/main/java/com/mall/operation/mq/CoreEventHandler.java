package com.mall.operation.mq;

import com.mall.common.event.EventEnvelope;

/** 由领域模块显式注册的核心事件处理器。 */
public interface CoreEventHandler {

    boolean supports(String eventType);

    void handle(EventEnvelope event);
}
