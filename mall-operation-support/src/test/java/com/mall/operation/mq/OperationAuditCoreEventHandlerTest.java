package com.mall.operation.mq;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

import com.mall.common.event.EventEnvelope;
import com.mall.system.service.OperationAuditService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class OperationAuditCoreEventHandlerTest {

    @Test
    void dispatchesOperationAuditToSystemDomainWithRuntimeEnvironment() {
        final OperationAuditService service = Mockito.mock(OperationAuditService.class);
        final OperationAuditCoreEventHandler handler = new OperationAuditCoreEventHandler(service, "SANDBOX");
        final EventEnvelope event = new EventEnvelope();
        event.setEventType("OPERATION_AUDIT");

        assertTrue(handler.supports("OPERATION_AUDIT"));
        handler.handle(event);

        verify(service).record(event, "SANDBOX");
    }
}
