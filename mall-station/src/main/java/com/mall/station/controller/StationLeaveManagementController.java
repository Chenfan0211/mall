package com.mall.station.controller;

import com.mall.api.station.dto.StationLeaveDTO;
import com.mall.api.station.vo.StationLeaveAuditVO;
import com.mall.api.station.vo.StationLeaveQueryVO;
import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.station.service.StationBaseService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/station/management/leaves")
public class StationLeaveManagementController {

    private final StationBaseService stationBaseService;

    public StationLeaveManagementController(final StationBaseService stationBaseService) {
        this.stationBaseService = stationBaseService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('station:leader-audit:view')")
    public Result<PageResult<StationLeaveDTO>> pageLeaves(@Valid final StationLeaveQueryVO query) {
        return Result.success(stationBaseService.pageLeaves(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('station:leader-audit:view')")
    public Result<StationLeaveDTO> getLeave(@PathVariable final Long id) {
        return Result.success(stationBaseService.getLeave(id));
    }

    @PostMapping("/{id}/audit")
    @PreAuthorize("hasAuthority('station:leader-audit:approve')")
    public Result<StationLeaveDTO> auditLeave(@PathVariable final Long id,
            @Valid @RequestBody final StationLeaveAuditVO request) {
        return Result.success(stationBaseService.auditLeave(id, request));
    }
}
