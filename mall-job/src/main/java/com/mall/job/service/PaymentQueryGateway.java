package com.mall.job.service;

/** Payment-domain channel query compensation boundary. */
public interface PaymentQueryGateway {
    void reconcile(String payNo, String idempotentKey);
}
