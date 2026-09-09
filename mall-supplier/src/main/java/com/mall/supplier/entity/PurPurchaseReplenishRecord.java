package com.mall.supplier.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

/** 供应商针对缺货反馈提交的补充供货记录。 */
@TableName("pur_purchase_replenish_record")
public class PurPurchaseReplenishRecord extends BaseEntity {
    private Long purchaseId;
    private Long purchaseItemId;
    private Long supplierId;
    private Long replenishQty;
    private String reason;
    private String idempotentKey;

    public Long getPurchaseId() { return purchaseId; }
    public void setPurchaseId(final Long value) { this.purchaseId = value; }
    public Long getPurchaseItemId() { return purchaseItemId; }
    public void setPurchaseItemId(final Long value) { this.purchaseItemId = value; }
    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(final Long value) { this.supplierId = value; }
    public Long getReplenishQty() { return replenishQty; }
    public void setReplenishQty(final Long value) { this.replenishQty = value; }
    public String getReason() { return reason; }
    public void setReason(final String value) { this.reason = value; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String value) { this.idempotentKey = value; }
}
