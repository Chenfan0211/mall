package com.mall.trade.service;

import com.mall.api.trade.dto.OrderDTO;

public interface OrderCommandService {
    OrderDTO markPaid(String orderNo, String payNo, String idempotentKey);

    OrderDTO timeoutClose(String orderNo, String idempotentKey);

    OrderDTO retryInventoryRelease(String orderNo, String idempotentKey);

    OrderDTO retryInventorySaleConfirmation(String orderNo, String idempotentKey);
}
