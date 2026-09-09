package com.mall.api.supplier.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;

public class PurchaseSupplementVO {
    private Long purchaseId;
    @NotNull(message = "仓库ID不能为空") private Long warehouseId;
    @NotNull(message = "城市ID不能为空") private Long cityId;
    @NotNull(message = "SKU ID不能为空") private Long skuId;
    @NotNull(message = "商品ID不能为空") private Long productId;
    @NotNull @Positive(message = "供货数量必须大于0") private Long quantity;
    private LocalDate deliveryDate;
    private String reason;
    @NotBlank(message = "幂等键不能为空") private String idempotentKey;
    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long v) { warehouseId = v; }
    public Long getCityId() { return cityId; }
    public void setCityId(Long v) { cityId = v; }
    public Long getSkuId() { return skuId; }
    public void setSkuId(Long v) { skuId = v; }
    public Long getProductId() { return productId; }
    public void setProductId(Long v) { productId = v; }
    public Long getQuantity() { return quantity; }
    public void setQuantity(Long v) { quantity = v; }
    public LocalDate getDeliveryDate() { return deliveryDate; }
    public void setDeliveryDate(LocalDate v) { deliveryDate = v; }
    public String getReason() { return reason; }
    public void setReason(String v) { reason = v; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(String v) { idempotentKey = v; }
    public Long getPurchaseId() { return purchaseId; }
    public void setPurchaseId(Long v) { purchaseId = v; }
}
