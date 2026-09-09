package com.mall.api.wms.dto;

import java.time.LocalDateTime;

public class OutboundRecheckDTO {

    private Long id;
    private Long outboundId;
    private Long pickTaskId;
    private Long warehouseId;
    private Long operatorId;
    private Long requiredQty;
    private Long checkedQty;
    private Long status;
    private String idempotentKey;
    private String failReason;
    private LocalDateTime createTime;

    public Long getId() { return id; }
    public void setId(final Long id) { this.id = id; }
    public Long getOutboundId() { return outboundId; }
    public void setOutboundId(final Long outboundId) { this.outboundId = outboundId; }
    public Long getPickTaskId() { return pickTaskId; }
    public void setPickTaskId(final Long pickTaskId) { this.pickTaskId = pickTaskId; }
    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(final Long warehouseId) { this.warehouseId = warehouseId; }
    public Long getOperatorId() { return operatorId; }
    public void setOperatorId(final Long operatorId) { this.operatorId = operatorId; }
    public Long getRequiredQty() { return requiredQty; }
    public void setRequiredQty(final Long requiredQty) { this.requiredQty = requiredQty; }
    public Long getCheckedQty() { return checkedQty; }
    public void setCheckedQty(final Long checkedQty) { this.checkedQty = checkedQty; }
    public Long getStatus() { return status; }
    public void setStatus(final Long status) { this.status = status; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String idempotentKey) { this.idempotentKey = idempotentKey; }
    public String getFailReason() { return failReason; }
    public void setFailReason(final String failReason) { this.failReason = failReason; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(final LocalDateTime createTime) { this.createTime = createTime; }
}
