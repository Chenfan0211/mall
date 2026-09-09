package com.mall.operation.mq;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("op_event_recovery_log")
public class EventRecoveryAudit {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String recoveryType;
    private Long eventId;
    private String consumerGroup;
    private String msgId;
    private String bizKey;
    private String eventType;
    private Integer eventVersion;
    private String beforeStatus;
    private String afterStatus;
    private String result;
    private Long operatorId;
    private String operatorName;
    private String reason;
    private String failReason;
    private LocalDateTime createTime;

    public Long getId() { return id; }
    public void setId(final Long value) { this.id = value; }
    public String getRecoveryType() { return recoveryType; }
    public void setRecoveryType(final String value) { this.recoveryType = value; }
    public Long getEventId() { return eventId; }
    public void setEventId(final Long value) { this.eventId = value; }
    public String getConsumerGroup() { return consumerGroup; }
    public void setConsumerGroup(final String value) { this.consumerGroup = value; }
    public String getMsgId() { return msgId; }
    public void setMsgId(final String value) { this.msgId = value; }
    public String getBizKey() { return bizKey; }
    public void setBizKey(final String value) { this.bizKey = value; }
    public String getEventType() { return eventType; }
    public void setEventType(final String value) { this.eventType = value; }
    public Integer getEventVersion() { return eventVersion; }
    public void setEventVersion(final Integer value) { this.eventVersion = value; }
    public String getBeforeStatus() { return beforeStatus; }
    public void setBeforeStatus(final String value) { this.beforeStatus = value; }
    public String getAfterStatus() { return afterStatus; }
    public void setAfterStatus(final String value) { this.afterStatus = value; }
    public String getResult() { return result; }
    public void setResult(final String value) { this.result = value; }
    public Long getOperatorId() { return operatorId; }
    public void setOperatorId(final Long value) { this.operatorId = value; }
    public String getOperatorName() { return operatorName; }
    public void setOperatorName(final String value) { this.operatorName = value; }
    public String getReason() { return reason; }
    public void setReason(final String value) { this.reason = value; }
    public String getFailReason() { return failReason; }
    public void setFailReason(final String value) { this.failReason = value; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(final LocalDateTime value) { this.createTime = value; }
}
