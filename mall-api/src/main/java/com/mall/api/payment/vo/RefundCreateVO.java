package com.mall.api.payment.vo;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;

/** 售后域请求支付域创建退款单。 */
public class RefundCreateVO {

    @NotNull(message = "订单ID不能为空")
    private Long orderId;

    @NotNull(message = "售后单ID不能为空")
    private Long afterSaleId;

    private Long orderItemId;

    @NotNull(message = "退款数量不能为空")
    @Min(value = 1, message = "退款数量必须大于0")
    private Long refundQty;

    @NotNull(message = "退款金额不能为空")
    @DecimalMin(value = "0.01", message = "退款金额必须大于0")
    private BigDecimal refundAmount;

    @NotBlank(message = "幂等键不能为空")
    private String idempotentKey;

    public Long getOrderId() { return orderId; }
    public void setOrderId(final Long orderId) { this.orderId = orderId; }
    public Long getAfterSaleId() { return afterSaleId; }
    public void setAfterSaleId(final Long afterSaleId) { this.afterSaleId = afterSaleId; }
    public Long getOrderItemId() { return orderItemId; }
    public void setOrderItemId(final Long orderItemId) { this.orderItemId = orderItemId; }
    public Long getRefundQty() { return refundQty; }
    public void setRefundQty(final Long refundQty) { this.refundQty = refundQty; }
    public BigDecimal getRefundAmount() { return refundAmount; }
    public void setRefundAmount(final BigDecimal refundAmount) { this.refundAmount = refundAmount; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String idempotentKey) { this.idempotentKey = idempotentKey; }
}
