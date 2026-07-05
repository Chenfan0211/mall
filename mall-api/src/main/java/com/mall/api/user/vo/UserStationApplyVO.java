package com.mall.api.user.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class UserStationApplyVO {

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotNull(message = "城市ID不能为空")
    private Long cityId;

    private Long stationId;

    @NotNull(message = "申请类型不能为空")
    private Long applyType;

    @NotBlank(message = "联系人不能为空")
    private String contactName;

    @NotBlank(message = "手机号不能为空")
    private String contactMobile;

    @NotBlank(message = "门店名称不能为空")
    private String storeName;

    @NotBlank(message = "门店地址不能为空")
    private String storeAddress;

    private String applyReason;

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
}
