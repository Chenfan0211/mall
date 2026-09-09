package com.mall.trade.mapper;

/** 截团时仍需履约的稳定订单商品行，供 WMS 建立配送批次绑定。 */
public record FulfillmentOrderItem(Long orderId, Long orderItemId, Long stationId,
        Long skuId, Long requiredQty) { }
