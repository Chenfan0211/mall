package com.mall.payment.service;

/** Payment-owned recovery command for processing and failed refund trades. */
public interface RefundRecoveryService {
    int recover(String idempotentKey);
}
