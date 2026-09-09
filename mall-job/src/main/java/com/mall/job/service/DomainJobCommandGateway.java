package com.mall.job.service;

/**
 * Boundary for scheduled commands that belong to another business domain.
 * mall-job may discover due records, but it must never mutate those domains'
 * tables directly.
 */
public interface DomainJobCommandGateway {

    int closeTimeoutOrder(String orderNo, String idempotentKey);

    int retryInventoryRelease(String orderNo, String idempotentKey);

    int retryInventorySaleConfirmation(String orderNo, String idempotentKey);

    int closePeriod(String periodNo, String idempotentKey);

    int createReconciliationBatch(String idempotentKey);
}
