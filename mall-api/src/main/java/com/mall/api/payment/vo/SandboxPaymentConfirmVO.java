package com.mall.api.payment.vo;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Sandbox 支付确认请求；金额和交易状态只能由支付域读取。 */
public class SandboxPaymentConfirmVO {

    @NotBlank(message = "幂等键不能为空")
    @Size(max = 128, message = "幂等键长度不能超过128")
    private String idempotentKey;

    public String getIdempotentKey() {
        return idempotentKey;
    }

    public void setIdempotentKey(final String idempotentKey) {
        this.idempotentKey = idempotentKey;
    }

    @JsonAnySetter
    public void rejectUnknownField(final String name, final Object value) {
        throw new IllegalArgumentException("Sandbox 支付确认不允许额外字段");
    }
}
