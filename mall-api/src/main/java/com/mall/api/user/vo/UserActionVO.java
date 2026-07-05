package com.mall.api.user.vo;

import jakarta.validation.constraints.NotNull;

public class UserActionVO {

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    private Long cityId;
    private Long stationId;
    private String reason;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(final Long userId) {
        this.userId = userId;
    }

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

    public String getReason() {
        return reason;
    }

    public void setReason(final String reason) {
        this.reason = reason;
    }
}
