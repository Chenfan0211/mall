package com.mall.report.dto;import java.time.LocalDateTime;
public record ReportExportTaskDTO(Long id,String exportTaskNo,Long reportType,Long accountId,String filterJson,Long fileAssetId,Long status,String failReason,LocalDateTime createTime){}
