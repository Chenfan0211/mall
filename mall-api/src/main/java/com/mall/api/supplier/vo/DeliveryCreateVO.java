package com.mall.api.supplier.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;
import com.mall.api.supplier.dto.DeliveryItemDTO;

public class DeliveryCreateVO {
    @NotNull(message = "采购单ID不能为空") private Long purchaseId;
    @NotNull(message = "预计到仓时间不能为空") private LocalDateTime expectedArrivalTime;
    private String contactName;
    private String contactMobile;
    private String vehicleNo;
    private String arrivalProofJson;
    @NotBlank(message = "幂等键不能为空") private String idempotentKey;
    private List<DeliveryItemDTO> items;
    public Long getPurchaseId() { return purchaseId; }
    public void setPurchaseId(Long v) { purchaseId = v; }
    public LocalDateTime getExpectedArrivalTime() { return expectedArrivalTime; }
    public void setExpectedArrivalTime(LocalDateTime v) { expectedArrivalTime = v; }
    public String getContactName() { return contactName; }
    public void setContactName(String v) { contactName = v; }
    public String getContactMobile() { return contactMobile; }
    public void setContactMobile(String v) { contactMobile = v; }
    public String getVehicleNo() { return vehicleNo; }
    public void setVehicleNo(String v) { vehicleNo = v; }
    public String getArrivalProofJson() { return arrivalProofJson; }
    public void setArrivalProofJson(String v) { arrivalProofJson = v; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(String v) { idempotentKey = v; }
    public List<DeliveryItemDTO> getItems() { return items; }
    public void setItems(List<DeliveryItemDTO> v) { items = v; }
}
