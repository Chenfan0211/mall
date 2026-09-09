package com.mall.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("afs_after_sale")
public class AfsAfterSale extends BaseEntity {

    private String afterSaleNo;
    private Long orderId;
    private String orderNo;
    private Long userId;
    private String idempotentKey;
    private Long cityId;
    private Long stationId;
    private Long afterSaleType;
    private Long status;
    private String applyReason;
    private BigDecimal refundAmount;
    private Long responsibilityType;
    private String currentRefundNo;
    private Long reservationConfirmStatus;
    private String reservationConfirmFailReason;
    private LocalDateTime reservationConfirmTime;

    public String getAfterSaleNo() {
        return afterSaleNo;
    }

    public void setAfterSaleNo(final String afterSaleNo) {
        this.afterSaleNo = afterSaleNo;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(final Long orderId) {
        this.orderId = orderId;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(final String orderNo) {
        this.orderNo = orderNo;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(final Long userId) {
        this.userId = userId;
    }

    public Long getCityId() {
        return cityId;
    }

    public void setCityId(final Long cityId) {
        this.cityId = cityId;
    }

    public Long getStationId() {
        return stationId;
    }

    public void setStationId(final Long stationId) {
        this.stationId = stationId;
    }

    public Long getAfterSaleType() {
        return afterSaleType;
    }

    public void setAfterSaleType(final Long afterSaleType) {
        this.afterSaleType = afterSaleType;
    }

    public Long getStatus() {
        return status;
    }

    public void setStatus(final Long status) {
        this.status = status;
    }

    public String getApplyReason() {
        return applyReason;
    }

    public void setApplyReason(final String applyReason) {
        this.applyReason = applyReason;
    }

    public java.math.BigDecimal getRefundAmount() {
        return refundAmount;
    }

    public void setRefundAmount(final java.math.BigDecimal refundAmount) {
        this.refundAmount = refundAmount;
    }

    public Long getResponsibilityType() {
        return responsibilityType;
    }

    public void setResponsibilityType(final Long responsibilityType) {
        this.responsibilityType = responsibilityType;
    }

    public String getIdempotentKey() { return idempotentKey; }

    public void setIdempotentKey(final String idempotentKey) { this.idempotentKey = idempotentKey; }

    public String getCurrentRefundNo() {
        return currentRefundNo;
    }

    public void setCurrentRefundNo(final String currentRefundNo) {
        this.currentRefundNo = currentRefundNo;
    }

    public Long getReservationConfirmStatus() {
        return reservationConfirmStatus;
    }

    public void setReservationConfirmStatus(final Long reservationConfirmStatus) {
        this.reservationConfirmStatus = reservationConfirmStatus;
    }

    public String getReservationConfirmFailReason() {
        return reservationConfirmFailReason;
    }

    public void setReservationConfirmFailReason(final String reservationConfirmFailReason) {
        this.reservationConfirmFailReason = reservationConfirmFailReason;
    }

    public LocalDateTime getReservationConfirmTime() {
        return reservationConfirmTime;
    }

    public void setReservationConfirmTime(final LocalDateTime reservationConfirmTime) {
        this.reservationConfirmTime = reservationConfirmTime;
    }
}
