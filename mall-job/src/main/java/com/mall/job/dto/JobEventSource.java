package com.mall.job.dto;

/** 定时批处理发生领域状态迁移前锁定的事件来源。 */
public class JobEventSource {

    private Long id;
    private String bizNo;
    private String payNo;
    private Long inventoryLockStatus;
    private Long inventoryLockRetryCount;

    public JobEventSource() {
    }

    public JobEventSource(final Long id, final String bizNo) {
        this.id = id;
        this.bizNo = bizNo;
    }

    public JobEventSource(final Long id, final String bizNo, final String payNo) {
        this.id = id;
        this.bizNo = bizNo;
        this.payNo = payNo;
    }

    public Long getId() {
        return id;
    }

    public void setId(final Long id) {
        this.id = id;
    }

    public String getBizNo() {
        return bizNo;
    }

    public void setBizNo(final String bizNo) {
        this.bizNo = bizNo;
    }

    public String getPayNo() {
        return payNo;
    }

    public void setPayNo(final String payNo) {
        this.payNo = payNo;
    }

    public Long getInventoryLockStatus() {
        return inventoryLockStatus;
    }

    public void setInventoryLockStatus(final Long inventoryLockStatus) {
        this.inventoryLockStatus = inventoryLockStatus;
    }

    public Long getInventoryLockRetryCount() {
        return inventoryLockRetryCount;
    }

    public void setInventoryLockRetryCount(final Long inventoryLockRetryCount) {
        this.inventoryLockRetryCount = inventoryLockRetryCount;
    }
}
