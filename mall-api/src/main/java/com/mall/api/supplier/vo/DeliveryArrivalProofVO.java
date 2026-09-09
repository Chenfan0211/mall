package com.mall.api.supplier.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public class DeliveryArrivalProofVO {
    @NotNull(message = "送货单ID不能为空") private Long deliveryId;
    @NotNull(message = "到仓时间不能为空") private LocalDateTime arrivalTime;
    @NotBlank(message = "到仓凭证不能为空") private String proofJson;
    private String remark;
    @NotBlank(message = "幂等键不能为空") private String idempotentKey;
    public Long getDeliveryId() { return deliveryId; }
    public void setDeliveryId(Long v) { deliveryId = v; }
    public LocalDateTime getArrivalTime() { return arrivalTime; }
    public void setArrivalTime(LocalDateTime v) { arrivalTime = v; }
    public String getProofJson() { return proofJson; }
    public void setProofJson(String v) { proofJson = v; }
    public String getRemark() { return remark; }
    public void setRemark(String v) { remark = v; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(String v) { idempotentKey = v; }
}
