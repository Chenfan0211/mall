package com.mall.job.service;

/** Payment-domain command boundary for retrying failed refunds. */
public interface PaymentRefundRetryGateway {
    int retryFailedRefunds(String idempotentKey);
}
