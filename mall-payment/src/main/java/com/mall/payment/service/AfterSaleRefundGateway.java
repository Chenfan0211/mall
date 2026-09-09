package com.mall.payment.service;

public interface AfterSaleRefundGateway {

    void markRefundResult(Long afterSaleId, String refundNo, boolean success, String failReason);
}
