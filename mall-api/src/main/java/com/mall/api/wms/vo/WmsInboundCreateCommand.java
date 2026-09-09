package com.mall.api.wms.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Supplier delivery -> WMS inbound command. The command is idempotent by deliveryId. */
public class WmsInboundCreateCommand {
    @NotNull private Long deliveryId;
    @NotNull private Long purchaseId;
    @NotNull private Long supplierId;
    @NotNull private Long warehouseId;
    @NotBlank private String sourceNo;
    @NotBlank private String idempotentKey;
    @NotEmpty @Valid private List<Item> items;

    public Long getDeliveryId() { return deliveryId; }
    public void setDeliveryId(final Long value) { deliveryId = value; }
    public Long getPurchaseId() { return purchaseId; }
    public void setPurchaseId(final Long value) { purchaseId = value; }
    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(final Long value) { supplierId = value; }
    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(final Long value) { warehouseId = value; }
    public String getSourceNo() { return sourceNo; }
    public void setSourceNo(final String value) { sourceNo = value; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String value) { idempotentKey = value; }
    public List<Item> getItems() { return items; }
    public void setItems(final List<Item> value) { items = value; }

    public static class Item {
        private Long deliveryItemId;
        private Long purchaseItemId;
        @NotNull private Long skuId;
        @NotNull private Long expectedQty;
        public Long getSkuId() { return skuId; }
        public void setSkuId(final Long value) { skuId = value; }
        public Long getExpectedQty() { return expectedQty; }
        public void setExpectedQty(final Long value) { expectedQty = value; }
        public Long getDeliveryItemId() { return deliveryItemId; }
        public void setDeliveryItemId(final Long value) { deliveryItemId = value; }
        public Long getPurchaseItemId() { return purchaseItemId; }
        public void setPurchaseItemId(final Long value) { purchaseItemId = value; }
    }
}
