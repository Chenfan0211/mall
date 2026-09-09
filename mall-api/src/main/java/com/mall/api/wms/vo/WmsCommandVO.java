package com.mall.api.wms.vo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class WmsCommandVO {

    @NotBlank(message = "幂等键不能为空")
    private String idempotentKey;

    @Min(value = 0, message = "实际数量不能为负数")
    private Long actualQty;

    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String idempotentKey) { this.idempotentKey = idempotentKey; }
    public Long getActualQty() { return actualQty; }
    public void setActualQty(final Long actualQty) { this.actualQty = actualQty; }
}
