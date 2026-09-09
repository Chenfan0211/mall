package com.mall.user.service;

import com.mall.api.trade.dto.FulfillmentTrackDTO;
import com.mall.api.trade.dto.OrderDTO;
import com.mall.api.trade.dto.OrderItemDTO;
import com.mall.api.user.vo.UserActionVO;
import com.mall.api.user.vo.UserOrderCancelVO;
import com.mall.api.user.vo.UserOrderQueryVO;
import com.mall.api.user.vo.UserOrderSubmitVO;
import com.mall.common.page.PageResult;
import java.util.List;

public interface UserOrderService {

    PageResult<OrderDTO> pageOrders(Long userId, UserOrderQueryVO query);

    OrderDTO submitOrder(Long userId, UserOrderSubmitVO request);

    OrderDTO getOrder(Long id, Long userId);

    OrderDTO cancelWaitPayOrder(Long id, Long userId, UserOrderCancelVO request);

    Boolean confirmOrderReceipt(Long id, Long userId, UserActionVO request);

    Boolean reorder(Long id, Long userId, UserActionVO request);

    PageResult<OrderItemDTO> pageOrderItems(Long userId, UserOrderQueryVO query);

    List<FulfillmentTrackDTO> listFulfillmentTracks(Long orderId, Long userId);

}
