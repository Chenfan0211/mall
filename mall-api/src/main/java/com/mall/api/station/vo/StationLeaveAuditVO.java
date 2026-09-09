package com.mall.api.station.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class StationLeaveAuditVO {

    @NotNull(message = "审核结果不能为空")
    private Boolean approved;

    @Size(max = 500, message = "审核备注不能超过500字")
    private String remark;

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
}
