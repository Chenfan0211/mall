package com.mall.finance.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;

@TableName("fin_supplier_inbound_basis")
public class FinSupplierInboundBasis extends BaseEntity {
    private Long deliveryId;
    private Long inboundId;
    private Long deliveryItemId;
    private Long purchaseItemId;
    private Long receivedQty;
    private Long rejectedQty;
    private String idempotentKey;
    public Long getDeliveryId() { return deliveryId; }
    public void setDeliveryId(final Long value) { deliveryId = value; }
    public Long getInboundId() { return inboundId; }
    public void setInboundId(final Long value) { inboundId = value; }
    public Long getDeliveryItemId() { return deliveryItemId; }
    public void setDeliveryItemId(final Long value) { deliveryItemId = value; }
    public Long getPurchaseItemId() { return purchaseItemId; }
    public void setPurchaseItemId(final Long value) { purchaseItemId = value; }
    public Long getReceivedQty() { return receivedQty; }
    public void setReceivedQty(final Long value) { receivedQty = value; }
    public Long getRejectedQty() { return rejectedQty; }
    public void setRejectedQty(final Long value) { rejectedQty = value; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String value) { idempotentKey = value; }
}
