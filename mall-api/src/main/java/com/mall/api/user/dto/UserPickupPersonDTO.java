package com.mall.api.user.dto;

import java.time.LocalDateTime;

public class UserPickupPersonDTO {

    private Long id;
    private Long userId;
    private String pickupName;
    private String pickupMobile;
    private Long defaultFlag;
    private Long status;
    private LocalDateTime createTime;

    public Long getId() {
        return id;
    }

    public void setId(final Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(final Long userId) {
        this.userId = userId;
    }

    public String getPickupName() {
        return pickupName;
    }

    public void setPickupName(final String pickupName) {
        this.pickupName = pickupName;
    }

    public String getPickupMobile() {
        return pickupMobile;
    }

    public void setPickupMobile(final String pickupMobile) {
        this.pickupMobile = pickupMobile;
    }

    public Long getDefaultFlag() {
        return defaultFlag;
    }

    public void setDefaultFlag(final Long defaultFlag) {
        this.defaultFlag = defaultFlag;
    }

    public Long getStatus() {
        return status;
    }

    public void setStatus(final Long status) {
        this.status = status;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(final LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
