package com.mall.api.user.vo;

public class UserActionVO {

    private Long stationId;
    private Long orderItemId;
    private Long deliveryStationId;
    private Long pickedQty;
    private String idempotentKey;
    private String reason;

    public Long getStationId() {
        return stationId;
    }

    public void setStationId(final Long stationId) {
        this.stationId = stationId;
    }

    public Long getOrderItemId() {
        return orderItemId;
    }

    public void setOrderItemId(final Long orderItemId) {
        this.orderItemId = orderItemId;
    }
    public Long getDeliveryStationId() { return deliveryStationId; }
    public void setDeliveryStationId(final Long value) { deliveryStationId = value; }
    public Long getPickedQty() { return pickedQty; }
    public void setPickedQty(final Long value) { pickedQty = value; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String value) { idempotentKey = value; }

    public String getReason() {
        return reason;
    }

    public void setReason(final String reason) {
        this.reason = reason;
    }
}
