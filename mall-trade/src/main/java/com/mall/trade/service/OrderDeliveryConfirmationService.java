package com.mall.trade.service;

import com.mall.api.trade.dto.OrderDeliveryConfirmResultDTO;
import com.mall.api.trade.vo.OrderDeliveryConfirmCommandVO;

public interface OrderDeliveryConfirmationService {
    OrderDeliveryConfirmResultDTO confirmDelivered(OrderDeliveryConfirmCommandVO command);
}
