package com.mall.api.wms.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;

/** 按入库明细提交本次收货增量，操作人从认证上下文取得。 */
public class WmsInboundReceiptCommand {
    @NotBlank
    private String idempotentKey;
    @NotEmpty
    @Valid
    private List<Item> items;

    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String value) { idempotentKey = value; }
    public List<Item> getItems() { return items; }
    public void setItems(final List<Item> value) { items = value; }

    public static class Item {
        @NotNull private Long inboundItemId;
        @NotNull @PositiveOrZero private Long receivedQty;
        @NotNull @PositiveOrZero private Long rejectedQty;
        @NotNull @PositiveOrZero private Long damagedQty;
        private String diffReason;

        public Long getInboundItemId() { return inboundItemId; }
        public void setInboundItemId(final Long value) { inboundItemId = value; }
        public Long getReceivedQty() { return receivedQty; }
        public void setReceivedQty(final Long value) { receivedQty = value; }
        public Long getRejectedQty() { return rejectedQty; }
        public void setRejectedQty(final Long value) { rejectedQty = value; }
        public Long getDamagedQty() { return damagedQty; }
        public void setDamagedQty(final Long value) { damagedQty = value; }
        public String getDiffReason() { return diffReason; }
        public void setDiffReason(final String value) { diffReason = value; }
    }
}
