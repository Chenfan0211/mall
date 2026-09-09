package com.mall.api.station.vo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Public station command: every ownership field is resolved by the server. */
public class StationExceptionSubmitVO {

    @NotNull(message = "订单商品行不能为空")
    private Long orderItemId;

    @NotNull(message = "异常数量不能为空")
    @Min(value = 1, message = "异常数量必须大于0")
    private Long qty;

    @NotBlank(message = "异常类型不能为空")
    @Size(max = 32, message = "异常类型最长32字符")
    private String exceptionType;

    @NotBlank(message = "异常原因不能为空")
    @Size(max = 500, message = "异常原因最长500字符")
    private String reason;

    @NotBlank(message = "幂等键不能为空")
    @Size(max = 64, message = "幂等键最长64字符")
    private String idempotentKey;

    public Long getOrderItemId() { return orderItemId; }
    public void setOrderItemId(final Long orderItemId) { this.orderItemId = orderItemId; }
    public Long getQty() { return qty; }
    public void setQty(final Long qty) { this.qty = qty; }
    public String getExceptionType() { return exceptionType; }
    public void setExceptionType(final String exceptionType) { this.exceptionType = exceptionType; }
    public String getReason() { return reason; }
    public void setReason(final String reason) { this.reason = reason; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String idempotentKey) { this.idempotentKey = idempotentKey; }
}
