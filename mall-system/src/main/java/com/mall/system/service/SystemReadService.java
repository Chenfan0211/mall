package com.mall.system.service;

import com.mall.common.page.PageResult;
import com.mall.system.dto.SystemConfigDTO;
import com.mall.system.dto.SystemOperationLogDTO;
import java.time.LocalDate;

public interface SystemReadService {
    PageResult<SystemConfigDTO> pageConfigs(long pageNum, long pageSize, String keyword, Long status,
                                             Long scopeType, String codePrefix);
    PageResult<SystemOperationLogDTO> pageOperationLogs(long pageNum, long pageSize, String keyword,
                                                         String moduleCode, Long resultStatus,
                                                         LocalDate startDate, LocalDate endDate);
}
