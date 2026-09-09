package com.mall.api.finance.command;

import java.math.BigDecimal;

public class WithdrawApplyCommand {

    private BigDecimal withdrawAmount;
    private String receiveAccountName;
    private String receiveAccountNo;
    private String idempotentKey;

    public BigDecimal getWithdrawAmount() { return withdrawAmount; }
    public void setWithdrawAmount(final BigDecimal withdrawAmount) { this.withdrawAmount = withdrawAmount; }
    public String getReceiveAccountName() { return receiveAccountName; }
    public void setReceiveAccountName(final String receiveAccountName) { this.receiveAccountName = receiveAccountName; }
    public String getReceiveAccountNo() { return receiveAccountNo; }
    public void setReceiveAccountNo(final String receiveAccountNo) { this.receiveAccountNo = receiveAccountNo; }
    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String idempotentKey) { this.idempotentKey = idempotentKey; }
}
