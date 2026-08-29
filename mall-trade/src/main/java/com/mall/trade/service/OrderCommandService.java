package com.mall.trade.service;

import com.mall.api.trade.dto.OrderDTO;

public interface OrderCommandService {
    OrderDTO markPaid(String orderNo, String payNo, String idempotentKey);
}
