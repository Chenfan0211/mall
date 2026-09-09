package com.mall.api.user.vo;

import jakarta.validation.constraints.NotBlank;
public class UserOrderCancelVO {

    @NotBlank(message = "取消原因不能为空")
    private String cancelReason;

    public String getCancelReason() {
        return cancelReason;
    }

    public void setCancelReason(final String cancelReason) {
        this.cancelReason = cancelReason;
    }
}
