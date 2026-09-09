package com.mall.job.service;

/**
 * WMS inventory lock command boundary used by scheduled compensation tasks.
 * mall-job must not update WMS inventory tables directly.
 */
public interface InventoryLockGateway {

    void release(String bizNo, String idempotentKey);

    void releaseOrphans(String idempotentKey);
}
