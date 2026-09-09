package com.mall.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

@TableName("usr_station_period_availability")
public class UsrStationPeriodAvailability extends BaseEntity {

    private Long stationId;
    private Long periodId;
    private Long availabilityStatus;
    private Long sourceLeaveId;
    private String reason;

    public Long getStationId() {
        return stationId;
    }

    public void setStationId(final Long stationId) {
        this.stationId = stationId;
    }

    public Long getPeriodId() {
        return periodId;
    }

    public void setPeriodId(final Long periodId) {
        this.periodId = periodId;
    }

    public Long getAvailabilityStatus() {
        return availabilityStatus;
    }

    public void setAvailabilityStatus(final Long availabilityStatus) {
        this.availabilityStatus = availabilityStatus;
    }

    public Long getSourceLeaveId() {
        return sourceLeaveId;
    }

    public void setSourceLeaveId(final Long sourceLeaveId) {
        this.sourceLeaveId = sourceLeaveId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(final String reason) {
        this.reason = reason;
    }
}
