package com.mall.api.wms.dto;

import java.time.LocalDate;

public class WmsOutboundTrendDTO {

    private LocalDate date;
    private Long orderCount;
    private Long outboundQty;

    public LocalDate getDate() { return date; }
    public void setDate(final LocalDate date) { this.date = date; }
    public Long getOrderCount() { return orderCount; }
    public void setOrderCount(final Long orderCount) { this.orderCount = orderCount; }
    public Long getOutboundQty() { return outboundQty; }
    public void setOutboundQty(final Long outboundQty) { this.outboundQty = outboundQty; }
}
