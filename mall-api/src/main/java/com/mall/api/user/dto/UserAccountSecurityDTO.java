package com.mall.api.user.dto;

public class UserAccountSecurityDTO {

    private Long userId;
    private String nickname;
    private String mobile;
    private Long uncompletedOrderCount;
    private Long processingAfterSaleCount;
    private Boolean canCancel;
    private String blockReason;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(final Long userId) {
        this.userId = userId;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(final String nickname) {
        this.nickname = nickname;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(final String mobile) {
        this.mobile = mobile;
    }

    public Long getUncompletedOrderCount() {
        return uncompletedOrderCount;
    }

    public void setUncompletedOrderCount(final Long uncompletedOrderCount) {
        this.uncompletedOrderCount = uncompletedOrderCount;
    }

    public Long getProcessingAfterSaleCount() {
        return processingAfterSaleCount;
    }

    public void setProcessingAfterSaleCount(final Long processingAfterSaleCount) {
        this.processingAfterSaleCount = processingAfterSaleCount;
    }

    public Boolean getCanCancel() {
        return canCancel;
    }

    public void setCanCancel(final Boolean canCancel) {
        this.canCancel = canCancel;
    }

    public String getBlockReason() {
        return blockReason;
    }

    public void setBlockReason(final String blockReason) {
        this.blockReason = blockReason;
    }
}
