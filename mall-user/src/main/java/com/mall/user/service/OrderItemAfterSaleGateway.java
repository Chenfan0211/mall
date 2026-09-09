package com.mall.user.service;

public interface OrderItemAfterSaleGateway {

    void reserve(Long afterSaleId, Long orderItemId, Long qty);
}
