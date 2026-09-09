package com.mall.job.service;

/** Payment cancellation command boundary used by scheduled compensation tasks. */
public interface PaymentCancelGateway {

    void cancel(String payNo, String idempotentKey);
}
