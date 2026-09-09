package com.mall.api.supplier.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** WMS 收货结果回写供应商域的内部命令。 */
public class DeliveryInboundResultVO {
    @NotNull(message = "送货单ID不能为空")
    private Long deliveryId;
    @NotBlank(message = "幂等键不能为空")
    private String idempotentKey;
    @NotEmpty(message = "收货明细不能为空")
    @Valid
    private List<Item> items;

    public Long getDeliveryId() { return deliveryId; }
    public void setDeliveryId(final Long deliveryId) { this.deliveryId = deliveryId; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String idempotentKey) { this.idempotentKey = idempotentKey; }
    public List<Item> getItems() { return items; }
    public void setItems(final List<Item> items) { this.items = items; }

    public static class Item {
        @NotNull(message = "送货明细ID不能为空")
        private Long deliveryItemId;
        @NotNull(message = "实收数量不能为空")
        private Long receivedQty;
        @NotNull(message = "拒收数量不能为空")
        private Long rejectedQty;
        private String diffReason;

        public Long getDeliveryItemId() { return deliveryItemId; }
        public void setDeliveryItemId(final Long deliveryItemId) { this.deliveryItemId = deliveryItemId; }
        public Long getReceivedQty() { return receivedQty; }
        public void setReceivedQty(final Long receivedQty) { this.receivedQty = receivedQty; }
        public Long getRejectedQty() { return rejectedQty; }
        public void setRejectedQty(final Long rejectedQty) { this.rejectedQty = rejectedQty; }
        public String getDiffReason() { return diffReason; }
        public void setDiffReason(final String diffReason) { this.diffReason = diffReason; }
    }
}
