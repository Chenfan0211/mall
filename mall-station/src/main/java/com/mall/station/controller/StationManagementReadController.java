package com.mall.station.controller;

import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.station.dto.LeaderApplicationDTO;
import com.mall.station.dto.LeaderScoreDTO;
import com.mall.station.service.StationManagementReadService;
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
public class StationManagementReadController {
    private final StationManagementReadService readService;

    public StationManagementReadController(final StationManagementReadService readService) { this.readService = readService; }

    @GetMapping("/api/station/base/leader-applications")
    @PreAuthorize("hasAuthority('station:leader-audit:view')")
    public Result<PageResult<LeaderApplicationDTO>> pageLeaderApplications(
            @RequestParam(defaultValue = "1") @Min(1) final long pageNum,
            @RequestParam(defaultValue = "20") @Min(1) @Max(200) final long pageSize,
            @RequestParam(required = false) final String keyword,
            @RequestParam(required = false) final Long cityId,
            @RequestParam(required = false) final Long stationId,
            @RequestParam(required = false) final Long status) {
        return Result.success(readService.pageLeaderApplications(pageNum, pageSize, keyword, cityId, stationId, status));
    }

    @GetMapping("/api/station/workbench/leader-scores")
    @PreAuthorize("hasAuthority('station:leader-score:view')")
    public Result<PageResult<LeaderScoreDTO>> pageLeaderScores(
            @RequestParam(defaultValue = "1") @Min(1) final long pageNum,
            @RequestParam(defaultValue = "20") @Min(1) @Max(200) final long pageSize,
            @RequestParam(required = false) final String keyword,
            @RequestParam(required = false) final Long cityId,
            @RequestParam(required = false) final Long stationId) {
        return Result.success(readService.pageLeaderScores(pageNum, pageSize, keyword, cityId, stationId));
    }
}
