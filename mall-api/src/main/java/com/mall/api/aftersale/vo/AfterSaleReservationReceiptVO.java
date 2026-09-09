package com.mall.api.aftersale.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class AfterSaleReservationReceiptVO {

    @NotNull(message = "确认结果不能为空")
    private Boolean confirmed;

    @Size(max = 500, message = "失败原因不能超过500个字符")
    private String failReason;

    @NotBlank(message = "幂等键不能为空")
    @Size(max = 128, message = "幂等键不能超过128个字符")
    private String idempotentKey;

    @NotNull(message = "订单商品ID不能为空")
    @Positive(message = "订单商品ID必须大于0")
    private Long orderItemId;

    public Boolean getConfirmed() {
        return confirmed;
    }

    public void setConfirmed(final Boolean confirmed) {
        this.confirmed = confirmed;
    }

    public String getFailReason() {
        return failReason;
    }

    public void setFailReason(final String failReason) {
        this.failReason = failReason;
    }

    public String getIdempotentKey() {
        return idempotentKey;
    }

    public void setIdempotentKey(final String idempotentKey) {
        this.idempotentKey = idempotentKey;
    }

    public Long getOrderItemId() {
        return orderItemId;
    }

    public void setOrderItemId(final Long orderItemId) {
        this.orderItemId = orderItemId;
    }
}
