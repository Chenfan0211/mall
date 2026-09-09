package com.mall.job.service;

/** Finance-domain command boundary for retrying failed split flows. */
public interface SplitRetryGateway {
    int retryFailedSplits(String idempotentKey);
}
