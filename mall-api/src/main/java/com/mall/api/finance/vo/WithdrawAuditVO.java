package com.mall.api.finance.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class WithdrawAuditVO {

    @NotNull(message = "审核结果不能为空")
    private Boolean approved;

    @Size(max = 500, message = "审核备注不能超过500字")
    private String remark;

    private Long operatorId;

    public Boolean getApproved() {
        return approved;
    }

    public void setApproved(final Boolean approved) {
        this.approved = approved;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(final String remark) {
        this.remark = remark;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(final Long operatorId) {
        this.operatorId = operatorId;
    }
}
