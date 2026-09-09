package com.mall.api.wms.dto;

import java.time.LocalDateTime;
import java.util.List;

public class WmsTaskDetailDTO {

    private String taskType;
    private Long taskId;
    private String bizNo;
    private String sourceNo;
    private Long warehouseId;
    private String warehouseName;
    private Long lineId;
    private String lineName;
    private String driverName;
    private Long status;
    private Long plannedQty;
    private Long actualQty;
    private Long shortageQty;
    private LocalDateTime createTime;
    private LocalDateTime completeTime;
    private List<WmsTaskItemDTO> items;

    public String getTaskType() { return taskType; }
    public void setTaskType(final String taskType) { this.taskType = taskType; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(final Long taskId) { this.taskId = taskId; }
    public String getBizNo() { return bizNo; }
    public void setBizNo(final String bizNo) { this.bizNo = bizNo; }
    public String getSourceNo() { return sourceNo; }
    public void setSourceNo(final String sourceNo) { this.sourceNo = sourceNo; }
    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(final Long warehouseId) { this.warehouseId = warehouseId; }
    public String getWarehouseName() { return warehouseName; }
    public void setWarehouseName(final String warehouseName) { this.warehouseName = warehouseName; }
    public Long getLineId() { return lineId; }
    public void setLineId(final Long lineId) { this.lineId = lineId; }
    public String getLineName() { return lineName; }
    public void setLineName(final String lineName) { this.lineName = lineName; }
    public String getDriverName() { return driverName; }
    public void setDriverName(final String driverName) { this.driverName = driverName; }
    public Long getStatus() { return status; }
    public void setStatus(final Long status) { this.status = status; }
    public Long getPlannedQty() { return plannedQty; }
    public void setPlannedQty(final Long plannedQty) { this.plannedQty = plannedQty; }
    public Long getActualQty() { return actualQty; }
    public void setActualQty(final Long actualQty) { this.actualQty = actualQty; }
    public Long getShortageQty() { return shortageQty; }
    public void setShortageQty(final Long shortageQty) { this.shortageQty = shortageQty; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(final LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getCompleteTime() { return completeTime; }
    public void setCompleteTime(final LocalDateTime completeTime) { this.completeTime = completeTime; }
    public List<WmsTaskItemDTO> getItems() { return items; }
    public void setItems(final List<WmsTaskItemDTO> items) { this.items = items; }
}
