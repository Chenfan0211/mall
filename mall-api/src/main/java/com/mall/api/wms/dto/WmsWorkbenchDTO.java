package com.mall.api.wms.dto;

import java.util.List;

public class WmsWorkbenchDTO {

    private Long pendingInbound;
    private Long pendingPutaway;
    private Long pendingPick;
    private Long pendingLoading;
    private Long pendingReturn;
    private Long frozenInventory;
    private Long completedToday;
    private List<WmsTodoDTO> todos;
    private List<WmsOutboundTrendDTO> outboundTrend;

    public Long getPendingInbound() { return pendingInbound; }
    public void setPendingInbound(final Long pendingInbound) { this.pendingInbound = pendingInbound; }
    public Long getPendingPutaway() { return pendingPutaway; }
    public void setPendingPutaway(final Long pendingPutaway) { this.pendingPutaway = pendingPutaway; }
    public Long getPendingPick() { return pendingPick; }
    public void setPendingPick(final Long pendingPick) { this.pendingPick = pendingPick; }
    public Long getPendingLoading() { return pendingLoading; }
    public void setPendingLoading(final Long pendingLoading) { this.pendingLoading = pendingLoading; }
    public Long getPendingReturn() { return pendingReturn; }
    public void setPendingReturn(final Long pendingReturn) { this.pendingReturn = pendingReturn; }
    public Long getFrozenInventory() { return frozenInventory; }
    public void setFrozenInventory(final Long frozenInventory) { this.frozenInventory = frozenInventory; }
    public Long getCompletedToday() { return completedToday; }
    public void setCompletedToday(final Long completedToday) { this.completedToday = completedToday; }
    public List<WmsTodoDTO> getTodos() { return todos; }
    public void setTodos(final List<WmsTodoDTO> todos) { this.todos = todos; }
    public List<WmsOutboundTrendDTO> getOutboundTrend() { return outboundTrend; }
    public void setOutboundTrend(final List<WmsOutboundTrendDTO> outboundTrend) { this.outboundTrend = outboundTrend; }
}
