package com.mall.finance.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.common.domain.BaseEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("fin_withdraw_apply")
public class FinWithdrawApply extends BaseEntity {

    private String withdrawNo;
    private Long accountId;
    private Long subjectType;
    private Long subjectId;
    private BigDecimal withdrawAmount;
    private String receiveAccountName;
    private String receiveAccountNo;
    private String receiveAccountCipher;
    private String receiveAccountLast4;
    private String keyVersion;
    private String idempotentKey;
    private Long auditStatus;
    private Long payStatus;
    private Long auditAccountId;
    private LocalDateTime auditTime;
    private String auditRemark;
    private String channelPayNo;
    private String payFailReason;

    public String getWithdrawNo() {
        return withdrawNo;
    }

    public void setWithdrawNo(final String withdrawNo) {
        this.withdrawNo = withdrawNo;
    }

    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(final Long accountId) {
        this.accountId = accountId;
    }

    public Long getSubjectType() {
        return subjectType;
    }

    public void setSubjectType(final Long subjectType) {
        this.subjectType = subjectType;
    }

    public Long getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(final Long subjectId) {
        this.subjectId = subjectId;
    }

    public BigDecimal getWithdrawAmount() {
        return withdrawAmount;
    }

    public void setWithdrawAmount(final BigDecimal withdrawAmount) {
        this.withdrawAmount = withdrawAmount;
    }

    public String getReceiveAccountName() {
        return receiveAccountName;
    }

    public void setReceiveAccountName(final String receiveAccountName) {
        this.receiveAccountName = receiveAccountName;
    }

    public String getReceiveAccountNo() {
        return receiveAccountNo;
    }

    public void setReceiveAccountNo(final String receiveAccountNo) {
        this.receiveAccountNo = receiveAccountNo;
    }

    public String getReceiveAccountCipher() { return receiveAccountCipher; }
    public void setReceiveAccountCipher(final String receiveAccountCipher) {
        this.receiveAccountCipher = receiveAccountCipher;
    }
    public String getReceiveAccountLast4() { return receiveAccountLast4; }
    public void setReceiveAccountLast4(final String receiveAccountLast4) {
        this.receiveAccountLast4 = receiveAccountLast4;
    }
    public String getKeyVersion() { return keyVersion; }
    public void setKeyVersion(final String keyVersion) { this.keyVersion = keyVersion; }

    public String getIdempotentKey() { return idempotentKey; }
    public void setIdempotentKey(final String idempotentKey) { this.idempotentKey = idempotentKey; }

    public Long getAuditStatus() {
        return auditStatus;
    }

    public void setAuditStatus(final Long auditStatus) {
        this.auditStatus = auditStatus;
    }

    public Long getPayStatus() {
        return payStatus;
    }

    public void setPayStatus(final Long payStatus) {
        this.payStatus = payStatus;
    }

    public Long getAuditAccountId() {
        return auditAccountId;
    }

    public void setAuditAccountId(final Long auditAccountId) {
        this.auditAccountId = auditAccountId;
    }

    public LocalDateTime getAuditTime() {
        return auditTime;
    }

    public void setAuditTime(final LocalDateTime auditTime) {
        this.auditTime = auditTime;
    }

    public String getAuditRemark() {
        return auditRemark;
    }

    public void setAuditRemark(final String auditRemark) {
        this.auditRemark = auditRemark;
    }

    public String getChannelPayNo() { return channelPayNo; }
    public void setChannelPayNo(final String channelPayNo) { this.channelPayNo = channelPayNo; }
    public String getPayFailReason() { return payFailReason; }
    public void setPayFailReason(final String payFailReason) { this.payFailReason = payFailReason; }
}
