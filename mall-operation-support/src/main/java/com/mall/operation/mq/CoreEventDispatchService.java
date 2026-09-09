package com.mall.operation.mq;

import com.mall.common.event.EventEnvelope;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

/** 只向明确声明支持该事件的领域 handler 分发，不推断业务副作用。 */
@Service
public class CoreEventDispatchService {

    private final List<CoreEventHandler> handlers;

    public CoreEventDispatchService(final ObjectProvider<CoreEventHandler> handlers) {
        this.handlers = handlers.orderedStream().toList();
    }

    public void handle(final EventEnvelope event) {
        boolean handled = false;
        for (final CoreEventHandler handler : handlers) {
            if (handler.supports(event.getEventType())) {
                handled = true;
                handler.handle(event);
            }
        }
        if (!handled) {
            throw new IllegalStateException("未注册核心事件领域处理器: " + event.getEventType());
        }
    }
}
