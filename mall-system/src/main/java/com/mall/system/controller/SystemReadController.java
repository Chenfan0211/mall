package com.mall.system.controller;

import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.system.dto.SystemConfigDTO;
import com.mall.system.dto.SystemOperationLogDTO;
import com.mall.system.service.SystemReadService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/system")
public class SystemReadController {
    private final SystemReadService systemReadService;

    public SystemReadController(final SystemReadService systemReadService) { this.systemReadService = systemReadService; }

    @GetMapping("/configs")
    @PreAuthorize("hasAuthority('system:config:view')")
    public Result<PageResult<SystemConfigDTO>> pageConfigs(
            @RequestParam(defaultValue = "1") @Min(1) final long pageNum,
            @RequestParam(defaultValue = "20") @Min(1) @Max(200) final long pageSize,
            @RequestParam(required = false) final String keyword,
            @RequestParam(required = false) final Long status,
            @RequestParam(required = false) final Long scopeType,
            @RequestParam(required = false) final String codePrefix) {
        return Result.success(systemReadService.pageConfigs(pageNum, pageSize, keyword, status, scopeType, codePrefix));
    }

    @GetMapping("/operation-logs")
    @PreAuthorize("hasAuthority('system:log:view')")
    public Result<PageResult<SystemOperationLogDTO>> pageOperationLogs(
            @RequestParam(defaultValue = "1") @Min(1) final long pageNum,
            @RequestParam(defaultValue = "20") @Min(1) @Max(200) final long pageSize,
            @RequestParam(required = false) final String keyword,
            @RequestParam(required = false) final String moduleCode,
            @RequestParam(required = false) final Long resultStatus,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate endDate) {
        return Result.success(systemReadService.pageOperationLogs(pageNum, pageSize, keyword, moduleCode,
                resultStatus, startDate, endDate));
    }
}
