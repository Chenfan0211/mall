package com.mall.operation.mq;

import com.mall.common.event.EventEnvelope;
import com.mall.notify.service.NotificationEventCommandService;
import org.springframework.stereotype.Component;

/** 将七类非退款核心事件交给通知领域形成可幂等的内部审计记录。 */
@Component
public class NotificationCoreEventHandler implements CoreEventHandler {

    private final NotificationEventCommandService notificationEventCommandService;

    public NotificationCoreEventHandler(final NotificationEventCommandService notificationEventCommandService) {
        this.notificationEventCommandService = notificationEventCommandService;
    }

    @Override
    public boolean supports(final String eventType) {
        return notificationEventCommandService.supports(eventType);
    }

    @Override
    public void handle(final EventEnvelope event) {
        notificationEventCommandService.recordEvent(event);
    }
}
