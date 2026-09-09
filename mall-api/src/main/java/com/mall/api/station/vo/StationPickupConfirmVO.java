package com.mall.api.station.vo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class StationPickupConfirmVO {

    @Min(value = 1, message = "核销数量必须大于0")
    private Long pickedQty;

    @NotNull(message = "配送自提点记录ID不能为空")
    private Long deliveryStationId;

    private String remark;

    @NotBlank(message = "核销幂等键不能为空")
    private String idempotentKey;

    public Long getPickedQty() {
        return pickedQty;
    }

    public void setPickedQty(final Long pickedQty) {
        this.pickedQty = pickedQty;
    }

    public Long getDeliveryStationId() {
        return deliveryStationId;
    }

    public void setDeliveryStationId(final Long deliveryStationId) {
        this.deliveryStationId = deliveryStationId;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(final String remark) {
        this.remark = remark;
    }

    public String getIdempotentKey() {
        return idempotentKey;
    }

    public void setIdempotentKey(final String idempotentKey) {
        this.idempotentKey = idempotentKey;
    }
}
