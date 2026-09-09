package com.mall.job.dto;

import java.time.LocalDateTime;

public record JobTaskDTO(Long id, String taskNo, String taskCode, String taskName, String bizType, String bizNo,
                         Long retryCount, LocalDateTime nextRetryTime, Long status, String failReason,
                         LocalDateTime createTime, LocalDateTime updateTime) {
}
