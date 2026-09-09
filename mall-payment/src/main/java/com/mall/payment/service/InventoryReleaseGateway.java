package com.mall.payment.service;

/** 支付终态变更后释放订单库存锁的内部端口。 */
public interface InventoryReleaseGateway {

    void release(String orderNo, Long accountId, String idempotentKey);
}
