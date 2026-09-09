package com.mall.operation.service;

import com.mall.api.trade.dto.OrderItemDTO;

public interface TradeOrderItemSnapshotGateway {
    OrderItemDTO getOrderItem(Long orderItemId);
}
