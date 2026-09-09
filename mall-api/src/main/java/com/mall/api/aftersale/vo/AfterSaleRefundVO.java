package com.mall.api.aftersale.vo;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

public class AfterSaleRefundVO {

    @NotBlank(message = "幂等键不能为空")
    private String idempotentKey;

    private String reason;

    private Long orderItemId;

    private Long refundQty;

    /** 售后商品行审核后的退款金额，仅由服务端从商品行快照写入。 */
    private BigDecimal refundAmount;

    public String getIdempotentKey() {
        return idempotentKey;
    }

    public void setIdempotentKey(final String idempotentKey) {
        this.idempotentKey = idempotentKey;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(final String reason) {
        this.reason = reason;
    }

    public Long getOrderItemId() {
        return orderItemId;
    }

    public void setOrderItemId(final Long orderItemId) {
        this.orderItemId = orderItemId;
    }

    public Long getRefundQty() { return refundQty; }

    public void setRefundQty(final Long refundQty) { this.refundQty = refundQty; }

    public BigDecimal getRefundAmount() { return refundAmount; }

    public void setRefundAmount(final BigDecimal refundAmount) { this.refundAmount = refundAmount; }
}
