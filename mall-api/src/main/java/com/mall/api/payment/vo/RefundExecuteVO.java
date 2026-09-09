package com.mall.api.payment.vo;

public class RefundExecuteVO {

    private String channelRefundNo;
    private String failReason;
    private Boolean success = true;

    public String getChannelRefundNo() {
        return channelRefundNo;
    }

    public void setChannelRefundNo(final String channelRefundNo) {
        this.channelRefundNo = channelRefundNo;
    }

    public String getFailReason() {
        return failReason;
    }

    public void setFailReason(final String failReason) {
        this.failReason = failReason;
    }

    public Boolean getSuccess() {
        return success;
    }

    public void setSuccess(final Boolean success) {
        this.success = success;
    }
}
