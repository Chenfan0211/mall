package com.mall.content.dto;
import java.time.LocalDateTime;
public record ActivityDTO(Long id, String activityNo, String activityCode, String activityName, Long activityType,
                          String positionCode, Long coverAssetId, LocalDateTime startTime, LocalDateTime endTime,
                          String description, Long status, LocalDateTime createTime, LocalDateTime updateTime) {}
