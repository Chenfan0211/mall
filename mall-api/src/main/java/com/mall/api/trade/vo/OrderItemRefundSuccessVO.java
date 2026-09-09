package com.mall.api.trade.vo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class OrderItemRefundSuccessVO {

    @NotNull(message = "售后单ID不能为空")
    private Long afterSaleId;

    @NotNull(message = "退款数量不能为空")
    @Min(value = 1, message = "退款数量必须大于0")
    private Long refundQty;

    @NotBlank(message = "退款单号不能为空")
    private String refundNo;

    public Long getAfterSaleId() { return afterSaleId; }
    public void setAfterSaleId(final Long afterSaleId) { this.afterSaleId = afterSaleId; }
    public Long getRefundQty() { return refundQty; }
    public void setRefundQty(final Long refundQty) { this.refundQty = refundQty; }
    public String getRefundNo() { return refundNo; }
    public void setRefundNo(final String refundNo) { this.refundNo = refundNo; }
}
