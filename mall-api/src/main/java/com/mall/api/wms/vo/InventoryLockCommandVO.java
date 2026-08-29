package com.mall.api.wms.vo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** 单个 SKU 的库存锁定请求。 */
public class InventoryLockCommandVO {

    @NotNull(message = "SKU不能为空")
    private Long skuId;

    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量必须大于0")
    private Long quantity;

    public Long getSkuId() {
        return skuId;
    }

    public void setSkuId(final Long skuId) {
        this.skuId = skuId;
    }

    public Long getQuantity() {
        return quantity;
    }

    public void setQuantity(final Long quantity) {
        this.quantity = quantity;
    }
}
