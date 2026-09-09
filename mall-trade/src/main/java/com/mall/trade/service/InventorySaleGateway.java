package com.mall.trade.service;

/** 交易订单支付成功后确认 WMS 锁定库存的内部端口。 */
public interface InventorySaleGateway {

    void confirmSold(String orderNo, Long accountId, String idempotentKey);

    void release(String orderNo, Long accountId, String idempotentKey);
}
