package com.mall.common.event;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("evt_outbox")
public class OutboxEvent {

    public enum Status { PENDING, PROCESSING, PUBLISHED, DEAD_LETTER }

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String msgId;
    private String traceId;
    private String producerService;
    private String bizKey;
    private String eventType;
    private Integer eventVersion;
    private LocalDateTime occurredAt;
    private String payload;
    private String status;
    private Integer retryCount;
    private LocalDateTime nextRetryAt;
    private String lastError;
    private String leaseOwner;
    private LocalDateTime leaseUntil;
    private LocalDateTime publishedAt;
    @TableField("create_time")
    private LocalDateTime createTime;
    @TableField("update_time")
    private LocalDateTime updateTime;

    public Long getId() { return id; }
    public void setId(final Long id) { this.id = id; }
    public String getMsgId() { return msgId; }
    public void setMsgId(final String msgId) { this.msgId = msgId; }
    public String getTraceId() { return traceId; }
    public void setTraceId(final String traceId) { this.traceId = traceId; }
    public String getProducerService() { return producerService; }
    public void setProducerService(final String producerService) { this.producerService = producerService; }
    public String getBizKey() { return bizKey; }
    public void setBizKey(final String bizKey) { this.bizKey = bizKey; }
    public String getEventType() { return eventType; }
    public void setEventType(final String eventType) { this.eventType = eventType; }
    public Integer getEventVersion() { return eventVersion; }
    public void setEventVersion(final Integer eventVersion) { this.eventVersion = eventVersion; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
    public void setOccurredAt(final LocalDateTime occurredAt) { this.occurredAt = occurredAt; }
    public String getPayload() { return payload; }
    public void setPayload(final String payload) { this.payload = payload; }
    public String getStatus() { return status; }
    public void setStatus(final String status) { this.status = status; }
    public Integer getRetryCount() { return retryCount; }
    public void setRetryCount(final Integer retryCount) { this.retryCount = retryCount; }
    public LocalDateTime getNextRetryAt() { return nextRetryAt; }
    public void setNextRetryAt(final LocalDateTime nextRetryAt) { this.nextRetryAt = nextRetryAt; }
    public String getLastError() { return lastError; }
    public void setLastError(final String lastError) { this.lastError = lastError; }
    public String getLeaseOwner() { return leaseOwner; }
    public void setLeaseOwner(final String leaseOwner) { this.leaseOwner = leaseOwner; }
    public LocalDateTime getLeaseUntil() { return leaseUntil; }
    public void setLeaseUntil(final LocalDateTime leaseUntil) { this.leaseUntil = leaseUntil; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(final LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(final LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(final LocalDateTime updateTime) { this.updateTime = updateTime; }
}
