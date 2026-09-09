package com.mall.system.dto;

import java.time.LocalDateTime;

public record SystemOperationLogDTO(Long id, String logNo, Long accountId, Long subjectType, Long subjectId,
                                    Long roleId, String portalCode, String moduleCode, String actionCode,
                                    String actionName, String authority, String dataScopeJson, String bizType,
                                    String bizNo, String idempotentKey, String beforeStatus, String afterStatus,
                                    String reason, Long resultStatus, String failReason, String ip, String traceId,
                                    String environmentMode, LocalDateTime createTime) {
}
