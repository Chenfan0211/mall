package com.mall.api.user.dto;

import java.time.LocalDateTime;

public class UserStationApplyDTO {

    private Long id;
    private String applyNo;
    private Long userId;
    private Long cityId;
    private Long stationId;
    private Long applyType;
    private String contactName;
    private String contactMobile;
    private String storeName;
    private String storeAddress;
    private String applyReason;
    private Long status;
    private String rejectReason;
    private LocalDateTime auditTime;
    private LocalDateTime createTime;

    public Long getId() {
        return id;
    }

    public void setId(final Long id) {
        this.id = id;
    }

    public String getApplyNo() {
        return applyNo;
    }

    public void setApplyNo(final String applyNo) {
        this.applyNo = applyNo;
    }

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

    public Long getApplyType() {
        return applyType;
    }

    public void setApplyType(final Long applyType) {
        this.applyType = applyType;
    }

    public String getContactName() {
        return contactName;
    }

    public void setContactName(final String contactName) {
        this.contactName = contactName;
    }

    public String getContactMobile() {
        return contactMobile;
    }

    public void setContactMobile(final String contactMobile) {
        this.contactMobile = contactMobile;
    }

    public String getStoreName() {
        return storeName;
    }

    public void setStoreName(final String storeName) {
        this.storeName = storeName;
    }

    public String getStoreAddress() {
        return storeAddress;
    }

    public void setStoreAddress(final String storeAddress) {
        this.storeAddress = storeAddress;
    }

    public String getApplyReason() {
        return applyReason;
    }

    public void setApplyReason(final String applyReason) {
        this.applyReason = applyReason;
    }

    public Long getStatus() {
        return status;
    }

    public void setStatus(final Long status) {
        this.status = status;
    }

    public String getRejectReason() {
        return rejectReason;
    }

    public void setRejectReason(final String rejectReason) {
        this.rejectReason = rejectReason;
    }

    public LocalDateTime getAuditTime() {
        return auditTime;
    }

    public void setAuditTime(final LocalDateTime auditTime) {
        this.auditTime = auditTime;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(final LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
