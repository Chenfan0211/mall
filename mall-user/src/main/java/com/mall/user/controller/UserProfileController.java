package com.mall.user.controller;

import com.mall.api.user.dto.UserAccountSecurityDTO;
import com.mall.api.user.dto.UserProfileDTO;
import com.mall.api.user.dto.UserPickupPersonDTO;
import com.mall.api.user.dto.UserStationApplyDTO;
import com.mall.api.user.vo.UserPickupPersonVO;
import com.mall.api.user.vo.UserProfileQueryVO;
import com.mall.api.user.vo.UserStationApplyVO;
import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.user.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/user")
public class UserProfileController {

    private final UserProfileService userProfileService;

    public UserProfileController(final UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @GetMapping("/receivers")
    public Result<PageResult<UserPickupPersonDTO>> pageReceivers(@Valid final UserProfileQueryVO query) {
        return Result.success(userProfileService.pageReceivers(query));
    }

    @PostMapping("/receivers")
    public Result<UserPickupPersonDTO> createReceiver(@Valid @RequestBody final UserPickupPersonVO request) {
        return Result.success(userProfileService.createReceiver(request));
    }

    @PutMapping("/receivers/{id}")
    public Result<UserPickupPersonDTO> updateReceiver(
            @PathVariable final Long id,
            @Valid @RequestBody final UserPickupPersonVO request) {
        return Result.success(userProfileService.updateReceiver(id, request));
    }

    @DeleteMapping("/receivers/{id}")
    public Result<Boolean> deleteReceiver(@PathVariable final Long id, @Valid final UserProfileQueryVO query) {
        return Result.success(userProfileService.deleteReceiver(id, query.getUserId()));
    }

    @PutMapping("/receivers/{id}/default")
    public Result<Boolean> setDefaultReceiver(@PathVariable final Long id, @Valid @RequestBody final UserProfileQueryVO request) {
        return Result.success(userProfileService.setDefaultReceiver(id, request.getUserId()));
    }

    @GetMapping("/station-applies")
    public Result<PageResult<UserStationApplyDTO>> pageStationApplies(@Valid final UserProfileQueryVO query) {
        return Result.success(userProfileService.pageStationApplies(query));
    }

    @GetMapping("/station-applies/latest")
    public Result<UserStationApplyDTO> getLatestStationApply(@Valid final UserProfileQueryVO query) {
        return Result.success(userProfileService.getLatestStationApply(query));
    }

    @PostMapping("/station-applies")
    public Result<UserStationApplyDTO> submitStationApply(@Valid @RequestBody final UserStationApplyVO request) {
        return Result.success(userProfileService.submitStationApply(request));
    }

    @GetMapping("/account/security-summary")
    public Result<UserAccountSecurityDTO> getAccountSecuritySummary(@Valid final UserProfileQueryVO query) {
        return Result.success(userProfileService.getAccountSecuritySummary(query));
    }

    @GetMapping("/profile")
    public Result<UserProfileDTO> getUserProfile(@Valid final UserProfileQueryVO query) {
        return Result.success(userProfileService.getUserProfile(query));
    }

    @PostMapping("/account/cancel")
    public Result<Boolean> cancelAccount(@Valid @RequestBody final UserProfileQueryVO request) {
        return Result.success(userProfileService.cancelAccount(request));
    }
}
