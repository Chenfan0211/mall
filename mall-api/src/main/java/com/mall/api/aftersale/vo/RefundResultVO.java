package com.mall.api.aftersale.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class RefundResultVO {

    @NotBlank(message = "退款单号不能为空")
    private String refundNo;

    @NotNull(message = "退款结果不能为空")
    private Boolean success;

    private String failReason;

    public String getRefundNo() { return refundNo; }
    public void setRefundNo(final String refundNo) { this.refundNo = refundNo; }
    public Boolean getSuccess() { return success; }
    public void setSuccess(final Boolean success) { this.success = success; }
    public String getFailReason() { return failReason; }
    public void setFailReason(final String failReason) { this.failReason = failReason; }
}
