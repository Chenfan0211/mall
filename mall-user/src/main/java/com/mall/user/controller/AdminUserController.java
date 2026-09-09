package com.mall.user.controller;

import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.user.dto.AdminUserDTO;
import com.mall.user.service.AdminUserService;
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
@RequestMapping("/api/user/admin/users")
public class AdminUserController {
    private final AdminUserService adminUserService;

    public AdminUserController(final AdminUserService adminUserService) { this.adminUserService = adminUserService; }

    @GetMapping
    @PreAuthorize("hasAuthority('user:user:view')")
    public Result<PageResult<AdminUserDTO>> pageUsers(
            @RequestParam(defaultValue = "1") @Min(1) final long pageNum,
            @RequestParam(defaultValue = "20") @Min(1) @Max(200) final long pageSize,
            @RequestParam(required = false) final String keyword,
            @RequestParam(required = false) final Long cityId,
            @RequestParam(required = false) final Long stationId,
            @RequestParam(required = false) final Long riskLevel,
            @RequestParam(required = false) final Long status) {
        return Result.success(adminUserService.pageUsers(pageNum, pageSize, keyword, cityId, stationId, riskLevel, status));
    }
}
