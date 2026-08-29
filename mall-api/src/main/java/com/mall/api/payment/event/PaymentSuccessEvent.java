package com.mall.api.payment.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 支付成功领域事件，供交易域幂等推进订单状态。 */
public class PaymentSuccessEvent {
    private String msgId;
    private String traceId;
    private String payNo;
    private String orderNo;
    private BigDecimal amount;
    private LocalDateTime occurredAt;

    public String getMsgId() { return msgId; }
    public void setMsgId(final String msgId) { this.msgId = msgId; }
    public String getTraceId() { return traceId; }
    public void setTraceId(final String traceId) { this.traceId = traceId; }
    public String getPayNo() { return payNo; }
    public void setPayNo(final String payNo) { this.payNo = payNo; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(final String orderNo) { this.orderNo = orderNo; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(final BigDecimal amount) { this.amount = amount; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
    public void setOccurredAt(final LocalDateTime occurredAt) { this.occurredAt = occurredAt; }
}
