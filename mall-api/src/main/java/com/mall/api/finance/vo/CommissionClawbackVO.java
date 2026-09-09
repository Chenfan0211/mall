package com.mall.api.finance.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** 退款成功后按订单商品行扣回已分账佣金。 */
public class CommissionClawbackVO {

    @NotNull(message = "订单商品ID不能为空")
    private Long orderItemId;

    private Long orderId;

    private String commissionNo;

    @NotNull(message = "退款数量不能为空")
    @Min(value = 1, message = "退款数量必须大于0")
    private Long refundQty;

    @NotNull(message = "退款金额不能为空")
    @DecimalMin(value = "0.0001", message = "退款金额必须大于0")
    private BigDecimal refundAmount;

    @NotBlank(message = "退款单号不能为空")
    private String refundNo;

    @NotBlank(message = "幂等键不能为空")
    private String idempotentKey;

    public Long getOrderItemId() { return orderItemId; }
    public void setOrderItemId(final Long orderItemId) { this.orderItemId = orderItemId; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(final Long orderId) { this.orderId = orderId; }
    public String getCommissionNo() { return commissionNo; }
    public void setCommissionNo(final String commissionNo) { this.commissionNo = commissionNo; }
    public Long getRefundQty() { return refundQty; }
    public void setRefundQty(final Long refundQty) { this.refundQty = refundQty; }
    public BigDecimal getRefundAmount() { return refundAmount; }
    public void setRefundAmount(final BigDecimal refundAmount) { this.refundAmount = refundAmount; }
    public String getRefundNo() { return refundNo; }
    public void setRefundNo(final String refundNo) { this.refundNo = refundNo; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String idempotentKey) { this.idempotentKey = idempotentKey; }
}
