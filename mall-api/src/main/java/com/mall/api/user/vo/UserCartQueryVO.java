package com.mall.api.user.vo;

import com.mall.common.page.PageQuery;
public class UserCartQueryVO extends PageQuery {

    private Long cityId;
    private Long stationId;
    private Long selectedFlag;
    private Long validStatus;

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

    public Long getSelectedFlag() {
        return selectedFlag;
    }

    public void setSelectedFlag(final Long selectedFlag) {
        this.selectedFlag = selectedFlag;
    }

    public Long getValidStatus() {
        return validStatus;
    }

    public void setValidStatus(final Long validStatus) {
        this.validStatus = validStatus;
    }
}
