package com.mall.api.wms.dto;

import java.time.LocalDate;
import java.util.List;

public class WmsDeliveryRouteDTO {

    private Long deliveryId;
    private String deliveryNo;
    private Long status;
    private LocalDate deliveryDate;
    private String warehouseName;
    private String lineName;
    private String driverName;
    private String driverMobile;
    private String vehicleNo;
    private Long cargoCount;
    private List<DeliveryStationDTO> stations;
    private List<WmsTaskItemDTO> items;

    public Long getDeliveryId() { return deliveryId; }
    public void setDeliveryId(final Long deliveryId) { this.deliveryId = deliveryId; }
    public String getDeliveryNo() { return deliveryNo; }
    public void setDeliveryNo(final String deliveryNo) { this.deliveryNo = deliveryNo; }
    public Long getStatus() { return status; }
    public void setStatus(final Long status) { this.status = status; }
    public LocalDate getDeliveryDate() { return deliveryDate; }
    public void setDeliveryDate(final LocalDate deliveryDate) { this.deliveryDate = deliveryDate; }
    public String getWarehouseName() { return warehouseName; }
    public void setWarehouseName(final String warehouseName) { this.warehouseName = warehouseName; }
    public String getLineName() { return lineName; }
    public void setLineName(final String lineName) { this.lineName = lineName; }
    public String getDriverName() { return driverName; }
    public void setDriverName(final String driverName) { this.driverName = driverName; }
    public String getDriverMobile() { return driverMobile; }
    public void setDriverMobile(final String driverMobile) { this.driverMobile = driverMobile; }
    public String getVehicleNo() { return vehicleNo; }
    public void setVehicleNo(final String vehicleNo) { this.vehicleNo = vehicleNo; }
    public Long getCargoCount() { return cargoCount; }
    public void setCargoCount(final Long cargoCount) { this.cargoCount = cargoCount; }
    public List<DeliveryStationDTO> getStations() { return stations; }
    public void setStations(final List<DeliveryStationDTO> stations) { this.stations = stations; }
    public List<WmsTaskItemDTO> getItems() { return items; }
    public void setItems(final List<WmsTaskItemDTO> items) { this.items = items; }
}
