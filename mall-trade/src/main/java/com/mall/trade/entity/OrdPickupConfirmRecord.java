package com.mall.trade.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

@TableName("ord_pickup_confirm_record")
public class OrdPickupConfirmRecord extends BaseEntity {
    private Long orderId; private Long orderItemId; private Long deliveryStationId; private Long pickedQty;
    private Long afterPickedQty; private Long afterItemFulfillStatus; private Long afterOrderTradeStatus;
    private Long afterOrderFulfillStatus; private Long sourceType; private Long operatorId; private Long operatorType;
    private String pickupRequestKey;
    private String responseSnapshot;
    public Long getOrderId() { return orderId; } public void setOrderId(Long v) { orderId = v; }
    public Long getOrderItemId() { return orderItemId; } public void setOrderItemId(Long v) { orderItemId = v; }
    public Long getDeliveryStationId() { return deliveryStationId; } public void setDeliveryStationId(Long v) { deliveryStationId = v; }
    public Long getPickedQty() { return pickedQty; } public void setPickedQty(Long v) { pickedQty = v; }
    public Long getAfterPickedQty() { return afterPickedQty; } public void setAfterPickedQty(Long v) { afterPickedQty = v; }
    public Long getAfterItemFulfillStatus() { return afterItemFulfillStatus; } public void setAfterItemFulfillStatus(Long v) { afterItemFulfillStatus = v; }
    public Long getAfterOrderTradeStatus() { return afterOrderTradeStatus; } public void setAfterOrderTradeStatus(Long v) { afterOrderTradeStatus = v; }
    public Long getAfterOrderFulfillStatus() { return afterOrderFulfillStatus; } public void setAfterOrderFulfillStatus(Long v) { afterOrderFulfillStatus = v; }
    public Long getSourceType() { return sourceType; } public void setSourceType(Long v) { sourceType = v; }
    public Long getOperatorId() { return operatorId; } public void setOperatorId(Long v) { operatorId = v; }
    public Long getOperatorType() { return operatorType; } public void setOperatorType(Long v) { operatorType = v; }
    public String getPickupRequestKey() { return pickupRequestKey; } public void setPickupRequestKey(String v) { pickupRequestKey = v; }
    public String getResponseSnapshot() { return responseSnapshot; } public void setResponseSnapshot(String v) { responseSnapshot = v; }
}
