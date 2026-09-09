package com.mall.trade.service;

import com.mall.api.trade.dto.OrderItemDTO;
import com.mall.api.trade.vo.OrderItemQueryVO;
import com.mall.common.page.PageResult;

public interface OrderItemService {

    PageResult<OrderItemDTO> pageOrderItems(OrderItemQueryVO query);

    OrderItemDTO getOrderItem(Long id);

    Boolean reserveAfterSaleQty(Long afterSaleId, Long orderItemId, Long qty);

    Boolean confirmAfterSaleQty(Long afterSaleId, Long orderItemId, Long qty);

    Boolean releaseAfterSaleQty(Long afterSaleId, Long orderItemId);

    Boolean recordRefundSuccess(Long afterSaleId, Long orderItemId, Long refundQty, String refundNo);

    Boolean releaseOneExpiredAfterSaleReservation();
}
