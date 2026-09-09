package com.mall.common.event;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("evt_consume_record")
public class EventConsumeRecord {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String consumerGroup;
    private String eventType;
    private String bizKey;
    private Integer eventVersion;
    private String msgId;
    private String payloadJson;
    private String status;
    private Integer retryCount;
    private String lastError;
    private String leaseOwner;
    private LocalDateTime leaseUntil;
    private LocalDateTime consumedAt;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public Long getId() { return id; }
    public void setId(final Long id) { this.id = id; }
    public String getConsumerGroup() { return consumerGroup; }
    public void setConsumerGroup(final String value) { this.consumerGroup = value; }
    public String getEventType() { return eventType; }
    public void setEventType(final String value) { this.eventType = value; }
    public String getBizKey() { return bizKey; }
    public void setBizKey(final String value) { this.bizKey = value; }
    public Integer getEventVersion() { return eventVersion; }
    public void setEventVersion(final Integer value) { this.eventVersion = value; }
    public String getMsgId() { return msgId; }
    public void setMsgId(final String value) { this.msgId = value; }
    public String getPayloadJson() { return payloadJson; }
    public void setPayloadJson(final String value) { this.payloadJson = value; }
    public String getStatus() { return status; }
    public void setStatus(final String value) { this.status = value; }
    public Integer getRetryCount() { return retryCount; }
    public void setRetryCount(final Integer value) { this.retryCount = value; }
    public String getLastError() { return lastError; }
    public void setLastError(final String value) { this.lastError = value; }
    public String getLeaseOwner() { return leaseOwner; }
    public void setLeaseOwner(final String value) { this.leaseOwner = value; }
    public LocalDateTime getLeaseUntil() { return leaseUntil; }
    public void setLeaseUntil(final LocalDateTime value) { this.leaseUntil = value; }
    public LocalDateTime getConsumedAt() { return consumedAt; }
    public void setConsumedAt(final LocalDateTime value) { this.consumedAt = value; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(final LocalDateTime value) { this.createTime = value; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(final LocalDateTime value) { this.updateTime = value; }
}
