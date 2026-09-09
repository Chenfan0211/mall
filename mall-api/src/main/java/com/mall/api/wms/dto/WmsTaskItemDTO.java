package com.mall.api.wms.dto;

public class WmsTaskItemDTO {

    private Long id;
    private Long skuId;
    private Long stationId;
    private Long plannedQty;
    private Long actualQty;
    private Long shortageQty;
    private String batchNo;
    private WmsBusinessSnapshotDTO snapshot;

    public Long getId() { return id; }
    public void setId(final Long id) { this.id = id; }
    public Long getSkuId() { return skuId; }
    public void setSkuId(final Long skuId) { this.skuId = skuId; }
    public Long getStationId() { return stationId; }
    public void setStationId(final Long stationId) { this.stationId = stationId; }
    public Long getPlannedQty() { return plannedQty; }
    public void setPlannedQty(final Long plannedQty) { this.plannedQty = plannedQty; }
    public Long getActualQty() { return actualQty; }
    public void setActualQty(final Long actualQty) { this.actualQty = actualQty; }
    public Long getShortageQty() { return shortageQty; }
    public void setShortageQty(final Long shortageQty) { this.shortageQty = shortageQty; }
    public String getBatchNo() { return batchNo; }
    public void setBatchNo(final String batchNo) { this.batchNo = batchNo; }
    public WmsBusinessSnapshotDTO getSnapshot() { return snapshot; }
    public void setSnapshot(final WmsBusinessSnapshotDTO snapshot) { this.snapshot = snapshot; }
}
