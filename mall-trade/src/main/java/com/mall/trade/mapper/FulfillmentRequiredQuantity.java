package com.mall.trade.mapper;

/** 订单域按团期和 SKU 汇总的实际应履约数量。 */
public class FulfillmentRequiredQuantity {
    private Long periodId;
    private Long skuId;
    private Long requiredQty;

    public FulfillmentRequiredQuantity() {
    }

    public FulfillmentRequiredQuantity(final Long periodId, final Long skuId, final Long requiredQty) {
        this.periodId = periodId;
        this.skuId = skuId;
        this.requiredQty = requiredQty;
    }

    public Long getPeriodId() {
        return periodId;
    }

    public void setPeriodId(final Long periodId) {
        this.periodId = periodId;
    }

    public Long getSkuId() {
        return skuId;
    }

    public void setSkuId(final Long skuId) {
        this.skuId = skuId;
    }

    public Long getRequiredQty() {
        return requiredQty;
    }

    public void setRequiredQty(final Long requiredQty) {
        this.requiredQty = requiredQty;
    }
}
