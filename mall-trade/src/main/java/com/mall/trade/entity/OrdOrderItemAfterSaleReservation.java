package com.mall.trade.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;
import java.time.LocalDateTime;

@TableName("ord_order_item_aftersale_reservation")
public class OrdOrderItemAfterSaleReservation extends BaseEntity {

    private Long afterSaleId;
    private Long orderItemId;
    private Long reservedQty;
    private Long reservationStatus;
    private String refundNo;
    private LocalDateTime expiresAt;

    public Long getAfterSaleId() { return afterSaleId; }
    public void setAfterSaleId(final Long afterSaleId) { this.afterSaleId = afterSaleId; }
    public Long getOrderItemId() { return orderItemId; }
    public void setOrderItemId(final Long orderItemId) { this.orderItemId = orderItemId; }
    public Long getReservedQty() { return reservedQty; }
    public void setReservedQty(final Long reservedQty) { this.reservedQty = reservedQty; }
    public Long getReservationStatus() { return reservationStatus; }
    public void setReservationStatus(final Long reservationStatus) { this.reservationStatus = reservationStatus; }
    public String getRefundNo() { return refundNo; }
    public void setRefundNo(final String refundNo) { this.refundNo = refundNo; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(final LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
}
