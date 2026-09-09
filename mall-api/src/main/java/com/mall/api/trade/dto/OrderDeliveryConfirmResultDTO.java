package com.mall.api.trade.dto;

/** 首次交付确认的不可变响应快照。 */
public class OrderDeliveryConfirmResultDTO {
    private Long orderId; private Long orderItemId; private Long acceptedQty; private Long pickedQty;
    private Long orderItemFulfillStatus; private Long orderTradeStatus; private Long orderFulfillStatus;
    private boolean orderCompleted;
    public Long getOrderId() { return orderId; } public void setOrderId(Long v) { orderId = v; }
    public Long getOrderItemId() { return orderItemId; } public void setOrderItemId(Long v) { orderItemId = v; }
    public Long getAcceptedQty() { return acceptedQty; } public void setAcceptedQty(Long v) { acceptedQty = v; }
    public Long getPickedQty() { return pickedQty; } public void setPickedQty(Long v) { pickedQty = v; }
    public Long getOrderItemFulfillStatus() { return orderItemFulfillStatus; } public void setOrderItemFulfillStatus(Long v) { orderItemFulfillStatus = v; }
    public Long getOrderTradeStatus() { return orderTradeStatus; } public void setOrderTradeStatus(Long v) { orderTradeStatus = v; }
    public Long getOrderFulfillStatus() { return orderFulfillStatus; } public void setOrderFulfillStatus(Long v) { orderFulfillStatus = v; }
    public boolean isOrderCompleted() { return orderCompleted; } public void setOrderCompleted(boolean v) { orderCompleted = v; }
}
