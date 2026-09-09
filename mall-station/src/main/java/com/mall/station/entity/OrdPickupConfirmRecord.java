package com.mall.station.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

@TableName("ord_pickup_confirm_record")
public class OrdPickupConfirmRecord extends BaseEntity {

    private Long orderItemId;
    private Long deliveryStationId;
    private Long pickedQty;
    private Long operatorId;
    private String pickupRequestKey;

    public Long getOrderItemId() { return orderItemId; }
    public void setOrderItemId(final Long orderItemId) { this.orderItemId = orderItemId; }
    public Long getDeliveryStationId() { return deliveryStationId; }
    public void setDeliveryStationId(final Long deliveryStationId) { this.deliveryStationId = deliveryStationId; }
    public Long getPickedQty() { return pickedQty; }
    public void setPickedQty(final Long pickedQty) { this.pickedQty = pickedQty; }
    public Long getOperatorId() { return operatorId; }
    public void setOperatorId(final Long operatorId) { this.operatorId = operatorId; }
    public String getPickupRequestKey() { return pickupRequestKey; }
    public void setPickupRequestKey(final String pickupRequestKey) { this.pickupRequestKey = pickupRequestKey; }
}
