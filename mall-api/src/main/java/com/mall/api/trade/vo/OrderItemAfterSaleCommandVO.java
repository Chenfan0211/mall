package com.mall.api.trade.vo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class OrderItemAfterSaleCommandVO {

    @NotNull(message = "售后单ID不能为空")
    private Long afterSaleId;

    @NotNull(message = "售后数量不能为空")
    @Min(value = 1, message = "售后数量必须大于0")
    private Long qty;

    public Long getAfterSaleId() { return afterSaleId; }
    public void setAfterSaleId(final Long afterSaleId) { this.afterSaleId = afterSaleId; }
    public Long getQty() { return qty; }
    public void setQty(final Long qty) { this.qty = qty; }
}
