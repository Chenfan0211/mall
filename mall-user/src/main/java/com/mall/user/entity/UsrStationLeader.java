package com.mall.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

@TableName("usr_station_leader")
public class UsrStationLeader extends BaseEntity {

    private Long stationId;
    private Long leaderId;
    private Long bindStatus;

    public Long getStationId() {
        return stationId;
    }

    public void setStationId(final Long stationId) {
        this.stationId = stationId;
    }

    public Long getLeaderId() {
        return leaderId;
    }

    public void setLeaderId(final Long leaderId) {
        this.leaderId = leaderId;
    }

    public Long getBindStatus() {
        return bindStatus;
    }

    public void setBindStatus(final Long bindStatus) {
        this.bindStatus = bindStatus;
    }
}
