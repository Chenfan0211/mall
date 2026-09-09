package com.mall.user.service;
import com.mall.api.trade.dto.OrderDeliveryConfirmResultDTO;
import com.mall.api.trade.vo.OrderDeliveryConfirmCommandVO;
public interface TradeDeliveryConfirmationGateway { OrderDeliveryConfirmResultDTO confirm(OrderDeliveryConfirmCommandVO command, Long accountId); }
