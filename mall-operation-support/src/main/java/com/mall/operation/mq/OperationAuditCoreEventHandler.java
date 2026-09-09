package com.mall.operation.mq;

import com.mall.common.event.EventEnvelope;
import com.mall.system.service.OperationAuditService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class OperationAuditCoreEventHandler implements CoreEventHandler {

    private final OperationAuditService operationAuditService;
    private final String environmentMode;

    public OperationAuditCoreEventHandler(final OperationAuditService operationAuditService,
            @Value("${mall.security.environment-mode:PROD}") final String environmentMode) {
        this.operationAuditService = operationAuditService;
        this.environmentMode = environmentMode;
    }

    @Override
    public boolean supports(final String eventType) {
        return "OPERATION_AUDIT".equals(eventType);
    }

    @Override
    public void handle(final EventEnvelope event) {
        operationAuditService.record(event, environmentMode);
    }
}
