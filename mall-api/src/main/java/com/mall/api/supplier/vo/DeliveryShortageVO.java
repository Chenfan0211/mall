package com.mall.api.supplier.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDateTime;

public class DeliveryShortageVO {
    private Long purchaseId;
    @NotNull(message = "采购明细ID不能为空") private Long purchaseItemId;
    @NotNull @Positive(message = "缺货数量必须大于0") private Long shortageQty;
    @NotBlank(message = "缺货原因不能为空") private String reason;
    private LocalDateTime expectedSupplyTime;
    @NotBlank(message = "幂等键不能为空") private String idempotentKey;
    public Long getPurchaseItemId() { return purchaseItemId; }
    public void setPurchaseItemId(Long v) { purchaseItemId = v; }
    public Long getPurchaseId() { return purchaseId; }
    public void setPurchaseId(Long v) { purchaseId = v; }
    public Long getShortageQty() { return shortageQty; }
    public void setShortageQty(Long v) { shortageQty = v; }
    public String getReason() { return reason; }
    public void setReason(String v) { reason = v; }
    public LocalDateTime getExpectedSupplyTime() { return expectedSupplyTime; }
    public void setExpectedSupplyTime(LocalDateTime v) { expectedSupplyTime = v; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(String v) { idempotentKey = v; }
}
