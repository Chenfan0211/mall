package com.mall.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.page.PageResult;
import com.mall.system.dto.SystemConfigDTO;
import com.mall.system.dto.SystemOperationLogDTO;
import com.mall.system.entity.SysConfig;
import com.mall.system.entity.SysOperationLog;
import com.mall.system.mapper.SysConfigMapper;
import com.mall.system.mapper.SysOperationLogMapper;
import com.mall.system.service.SystemReadService;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class SystemReadServiceImpl implements SystemReadService {
    private final SysConfigMapper configMapper;
    private final SysOperationLogMapper operationLogMapper;

    public SystemReadServiceImpl(final SysConfigMapper configMapper, final SysOperationLogMapper operationLogMapper) {
        this.configMapper = configMapper;
        this.operationLogMapper = operationLogMapper;
    }

    @Override
    public PageResult<SystemConfigDTO> pageConfigs(final long pageNum, final long pageSize, final String keyword,
                                                    final Long status, final Long scopeType, final String codePrefix) {
        final LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<SysConfig>()
                .eq(status != null, SysConfig::getStatus, status)
                .eq(scopeType != null, SysConfig::getConfigScopeType, scopeType)
                .likeRight(StringUtils.hasText(codePrefix), SysConfig::getConfigCode, codePrefix)
                .and(StringUtils.hasText(keyword), q -> q.like(SysConfig::getConfigCode, keyword)
                        .or().like(SysConfig::getConfigName, keyword))
                .orderByAsc(SysConfig::getConfigCode).orderByDesc(SysConfig::getVersionNo);
        final Page<SysConfig> page = configMapper.selectPage(Page.of(pageNum, pageSize), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toConfigDTO).toList());
    }

    @Override
    public PageResult<SystemOperationLogDTO> pageOperationLogs(final long pageNum, final long pageSize,
                                                                final String keyword, final String moduleCode,
                                                                final Long resultStatus, final LocalDate startDate,
                                                                final LocalDate endDate) {
        final LambdaQueryWrapper<SysOperationLog> wrapper = new LambdaQueryWrapper<SysOperationLog>()
                .eq(StringUtils.hasText(moduleCode), SysOperationLog::getModuleCode, moduleCode)
                .eq(resultStatus != null, SysOperationLog::getResultStatus, resultStatus)
                .ge(startDate != null, SysOperationLog::getCreateTime, startDate == null ? null : startDate.atStartOfDay())
                .lt(endDate != null, SysOperationLog::getCreateTime, endDate == null ? null : endDate.plusDays(1).atStartOfDay())
                .and(StringUtils.hasText(keyword), q -> q.like(SysOperationLog::getLogNo, keyword)
                        .or().like(SysOperationLog::getActionName, keyword)
                        .or().like(SysOperationLog::getBizNo, keyword))
                .orderByDesc(SysOperationLog::getCreateTime);
        final Page<SysOperationLog> page = operationLogMapper.selectPage(Page.of(pageNum, pageSize), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(this::toLogDTO).toList());
    }

    private SystemConfigDTO toConfigDTO(final SysConfig row) {
        return new SystemConfigDTO(row.getId(), row.getConfigCode(), row.getConfigName(), row.getConfigValue(),
                row.getConfigScopeType(), row.getConfigScopeId(), row.getVersionNo(), row.getStatus(),
                row.getCreateTime(), row.getUpdateTime());
    }

    private SystemOperationLogDTO toLogDTO(final SysOperationLog row) {
        return new SystemOperationLogDTO(row.getId(), row.getLogNo(), row.getAccountId(), row.getSubjectType(),
                row.getSubjectId(), row.getRoleId(), row.getPortalCode(), row.getModuleCode(), row.getActionCode(),
                row.getActionName(), row.getAuthority(), row.getDataScopeJson(), row.getBizType(), row.getBizNo(),
                row.getIdempotentKey(), row.getBeforeStatus(), row.getAfterStatus(), row.getReason(),
                row.getResultStatus(), row.getFailReason(), row.getIp(), row.getTraceId(), row.getEnvironmentMode(),
                row.getCreateTime());
    }
}
