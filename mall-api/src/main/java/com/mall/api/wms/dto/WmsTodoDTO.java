package com.mall.api.wms.dto;

import java.time.LocalDateTime;

public class WmsTodoDTO {

    private String taskType;
    private Long taskId;
    private String bizNo;
    private Long status;
    private String title;
    private LocalDateTime createTime;

    public String getTaskType() { return taskType; }
    public void setTaskType(final String taskType) { this.taskType = taskType; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(final Long taskId) { this.taskId = taskId; }
    public String getBizNo() { return bizNo; }
    public void setBizNo(final String bizNo) { this.bizNo = bizNo; }
    public Long getStatus() { return status; }
    public void setStatus(final Long status) { this.status = status; }
    public String getTitle() { return title; }
    public void setTitle(final String title) { this.title = title; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(final LocalDateTime createTime) { this.createTime = createTime; }
}
