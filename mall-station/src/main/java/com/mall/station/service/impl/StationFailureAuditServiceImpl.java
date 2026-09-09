package com.mall.station.service.impl;

import com.mall.common.audit.OperationAuditEventFactory;
import com.mall.common.event.OutboxPublisher;
import com.mall.station.service.StationFailureAuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class StationFailureAuditServiceImpl implements StationFailureAuditService {

    private final OutboxPublisher outboxPublisher;
    private final TransactionTemplate requiresNew;

    public StationFailureAuditServiceImpl(final OutboxPublisher outboxPublisher,
            final PlatformTransactionManager transactionManager) {
        this.outboxPublisher = outboxPublisher;
        this.requiresNew = new TransactionTemplate(transactionManager);
        this.requiresNew.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public void recordFailure(final String authority, final String bizType, final String bizNo,
            final String idempotentKey, final int httpStatus) {
        requiresNew.executeWithoutResult(status -> outboxPublisher.enqueue(
                OperationAuditEventFactory.failure(authority, bizType, bizNo, idempotentKey,
                        "HTTP_" + httpStatus)));
    }
}
