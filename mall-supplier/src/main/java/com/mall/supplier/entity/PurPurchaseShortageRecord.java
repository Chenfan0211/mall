package com.mall.supplier.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

/** 供应商针对采购明细提交的缺货反馈。 */
@TableName("pur_purchase_shortage_record")
public class PurPurchaseShortageRecord extends BaseEntity {
    private Long purchaseId;
    private Long purchaseItemId;
    private Long supplierId;
    private Long shortageQty;
    private String reason;
    private String idempotentKey;

    public Long getPurchaseId() { return purchaseId; }
    public void setPurchaseId(final Long value) { this.purchaseId = value; }
    public Long getPurchaseItemId() { return purchaseItemId; }
    public void setPurchaseItemId(final Long value) { this.purchaseItemId = value; }
    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(final Long value) { this.supplierId = value; }
    public Long getShortageQty() { return shortageQty; }
    public void setShortageQty(final Long value) { this.shortageQty = value; }
    public String getReason() { return reason; }
    public void setReason(final String value) { this.reason = value; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String value) { this.idempotentKey = value; }
}
