package com.mall.api.finance.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class WithdrawPayVO {

    @NotNull(message = "打款结果不能为空")
    private Boolean success;

    @Size(max = 128, message = "渠道流水号不能超过128字")
    private String channelPayNo;

    @Size(max = 500, message = "失败原因不能超过500字")
    private String failReason;

    public Boolean getSuccess() {
        return success;
    }

    public void setSuccess(final Boolean success) {
        this.success = success;
    }

    public String getChannelPayNo() {
        return channelPayNo;
    }

    public void setChannelPayNo(final String channelPayNo) {
        this.channelPayNo = channelPayNo;
    }

    public String getFailReason() {
        return failReason;
    }

    public void setFailReason(final String failReason) {
        this.failReason = failReason;
    }
}
