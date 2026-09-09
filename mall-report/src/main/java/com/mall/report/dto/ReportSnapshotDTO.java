package com.mall.report.dto;import java.time.LocalDate;import java.time.LocalDateTime;
public record ReportSnapshotDTO(Long id,String snapshotNo,Long reportType,LocalDate statDate,Long cityId,Long supplierId,Long stationId,Long warehouseId,String metricJson,Long status,LocalDateTime createTime){}
