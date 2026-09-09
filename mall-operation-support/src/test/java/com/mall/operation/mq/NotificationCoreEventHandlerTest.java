package com.mall.operation.mq;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

import com.mall.common.event.EventEnvelope;
import com.mall.notify.service.NotificationEventCommandService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;

class NotificationCoreEventHandlerTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "ORDER_CREATED",
            "PAYMENT_SUCCESS",
            "ORDER_PAY_TIMEOUT",
            "SALE_PERIOD_CLOSED",
            "OUTBOUND_COMPLETED",
            "AFTERSALE_APPROVED",
            "ORDER_COMPLETED"
    })
    void supports_notificationAuditEvent_returnsTrue(final String eventType) {
        final NotificationEventCommandService service = Mockito.mock(NotificationEventCommandService.class);
        Mockito.when(service.supports(eventType)).thenReturn(true);
        final NotificationCoreEventHandler handler = new NotificationCoreEventHandler(service);

        assertTrue(handler.supports(eventType));
    }

    @Test
    void supports_refundSuccess_returnsFalseBecauseFinanceOwnsIt() {
        final NotificationEventCommandService service = Mockito.mock(NotificationEventCommandService.class);
        final NotificationCoreEventHandler handler = new NotificationCoreEventHandler(service);

        assertFalse(handler.supports("REFUND_SUCCESS"));
    }

    @Test
    void handle_supportedEvent_delegatesToNotificationDomainCommand() {
        final NotificationEventCommandService service = Mockito.mock(NotificationEventCommandService.class);
        final NotificationCoreEventHandler handler = new NotificationCoreEventHandler(service);
        final EventEnvelope event = new EventEnvelope("msg-1", "trace-1", "ORD-1", "ORDER_CREATED", 1,
                LocalDateTime.of(2026, 8, 30, 9, 0), "{}");

        handler.handle(event);

        verify(service).recordEvent(event);
    }
}
