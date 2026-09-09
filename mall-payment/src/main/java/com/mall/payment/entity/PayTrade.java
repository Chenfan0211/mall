package com.mall.payment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("pay_trade")
public class PayTrade extends BaseEntity {

    private String payNo;
    private Long orderId;
    private String orderNo;
    private Long channelType;
    private BigDecimal payAmount;
    private Long tradeStatus;
    private String channelTradeNo;
    private String failReason;
    private String prepayId;
    private String prepayAppId;
    private String prepayTimeStamp;
    private String prepayNonceStr;
    private String prepayPackage;
    private String prepaySignType;
    private String prepayPaySign;
    private LocalDateTime prepayExpireTime;
    private LocalDateTime payTime;
    private String idempotentKey;
    private String sandboxConfirmKey;

    public String getPayNo() {
        return payNo;
    }

    public void setPayNo(final String payNo) {
        this.payNo = payNo;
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

    public Long getChannelType() {
        return channelType;
    }

    public void setChannelType(final Long channelType) {
        this.channelType = channelType;
    }

    public BigDecimal getPayAmount() {
        return payAmount;
    }

    public void setPayAmount(final BigDecimal payAmount) {
        this.payAmount = payAmount;
    }

    public Long getTradeStatus() {
        return tradeStatus;
    }

    public void setTradeStatus(final Long tradeStatus) {
        this.tradeStatus = tradeStatus;
    }

    public String getChannelTradeNo() {
        return channelTradeNo;
    }

    public void setChannelTradeNo(final String channelTradeNo) {
        this.channelTradeNo = channelTradeNo;
    }

    public String getFailReason() { return failReason; }
    public void setFailReason(final String failReason) { this.failReason = failReason; }

    public String getPrepayId() { return prepayId; }
    public void setPrepayId(final String prepayId) { this.prepayId = prepayId; }
    public String getPrepayAppId() { return prepayAppId; }
    public void setPrepayAppId(final String prepayAppId) { this.prepayAppId = prepayAppId; }
    public String getPrepayTimeStamp() { return prepayTimeStamp; }
    public void setPrepayTimeStamp(final String prepayTimeStamp) { this.prepayTimeStamp = prepayTimeStamp; }
    public String getPrepayNonceStr() { return prepayNonceStr; }
    public void setPrepayNonceStr(final String prepayNonceStr) { this.prepayNonceStr = prepayNonceStr; }
    public String getPrepayPackage() { return prepayPackage; }
    public void setPrepayPackage(final String prepayPackage) { this.prepayPackage = prepayPackage; }
    public String getPrepaySignType() { return prepaySignType; }
    public void setPrepaySignType(final String prepaySignType) { this.prepaySignType = prepaySignType; }
    public String getPrepayPaySign() { return prepayPaySign; }
    public void setPrepayPaySign(final String prepayPaySign) { this.prepayPaySign = prepayPaySign; }
    public LocalDateTime getPrepayExpireTime() { return prepayExpireTime; }
    public void setPrepayExpireTime(final LocalDateTime prepayExpireTime) { this.prepayExpireTime = prepayExpireTime; }

    public LocalDateTime getPayTime() {
        return payTime;
    }

    public void setPayTime(final LocalDateTime payTime) {
        this.payTime = payTime;
    }

    public String getIdempotentKey() {
        return idempotentKey;
    }

    public void setIdempotentKey(final String idempotentKey) {
        this.idempotentKey = idempotentKey;
    }

    public String getSandboxConfirmKey() {
        return sandboxConfirmKey;
    }

    public void setSandboxConfirmKey(final String sandboxConfirmKey) {
        this.sandboxConfirmKey = sandboxConfirmKey;
    }
}
