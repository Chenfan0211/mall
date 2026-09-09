package com.mall.api.user.vo;

import jakarta.validation.constraints.NotNull;

public class UserArrivalNoticeVO {

    private Long cityId;
    private Long stationId;
    private Long skuId;

    public Long getCityId() {
        return cityId;
    }

    public void setCityId(final Long cityId) {
        this.cityId = cityId;
    }

    public Long getStationId() {
        return stationId;
    }

    public void setStationId(final Long stationId) {
        this.stationId = stationId;
    }

    public Long getSkuId() {
        return skuId;
    }

    public void setSkuId(final Long skuId) {
        this.skuId = skuId;
    }
}
