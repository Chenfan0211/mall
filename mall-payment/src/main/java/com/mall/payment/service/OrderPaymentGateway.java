package com.mall.payment.service;

/** 支付域推进交易订单状态的内部端口。 */
public interface OrderPaymentGateway {

    void markPaid(String orderNo, String payNo, String idempotentKey);
}
