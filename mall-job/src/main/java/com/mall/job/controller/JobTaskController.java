package com.mall.job.controller;

import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.job.dto.JobTaskDTO;
import com.mall.job.service.JobTaskQueryService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/job/tasks")
public class JobTaskController {
    private final JobTaskQueryService taskQueryService;

    public JobTaskController(final JobTaskQueryService taskQueryService) { this.taskQueryService = taskQueryService; }

    @GetMapping
    @PreAuthorize("hasAuthority('system:task:view')")
    public Result<PageResult<JobTaskDTO>> pageTasks(
            @RequestParam(defaultValue = "1") @Min(1) final long pageNum,
            @RequestParam(defaultValue = "20") @Min(1) @Max(200) final long pageSize,
            @RequestParam(required = false) final String keyword,
            @RequestParam(required = false) final String taskCode,
            @RequestParam(required = false) final Long status) {
        return Result.success(taskQueryService.pageTasks(pageNum, pageSize, keyword, taskCode, status));
    }
}
