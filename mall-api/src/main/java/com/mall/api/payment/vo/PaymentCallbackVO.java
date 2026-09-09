package com.mall.api.payment.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class PaymentCallbackVO {

    @NotBlank
    private String payNo;

    @NotNull
    private Long tradeStatus;

    @NotBlank
    private String channelTradeNo;

    private BigDecimal payAmount;

    private String signature;

    private Long timestamp;

    private String nonce;

    private String failReason;

    public String getPayNo() {
        return payNo;
    }

    public void setPayNo(final String payNo) {
        this.payNo = payNo;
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

    public BigDecimal getPayAmount() { return payAmount; }
    public void setPayAmount(final BigDecimal payAmount) { this.payAmount = payAmount; }
    public String getSignature() { return signature; }
    public void setSignature(final String signature) { this.signature = signature; }

    public Long getTimestamp() { return timestamp; }
    public void setTimestamp(final Long timestamp) { this.timestamp = timestamp; }
    public String getNonce() { return nonce; }
    public void setNonce(final String nonce) { this.nonce = nonce; }
    public String getFailReason() { return failReason; }
    public void setFailReason(final String failReason) { this.failReason = failReason; }
}
