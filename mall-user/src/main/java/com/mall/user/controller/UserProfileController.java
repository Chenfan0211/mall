package com.mall.user.controller;

import com.mall.api.user.dto.UserAccountSecurityDTO;
import com.mall.api.user.dto.UserProfileDTO;
import com.mall.api.user.dto.UserPickupPersonDTO;
import com.mall.api.user.dto.UserStationApplyDTO;
import com.mall.api.user.vo.UserPickupPersonVO;
import com.mall.api.user.vo.UserProfileQueryVO;
import com.mall.api.user.vo.UserStationApplyVO;
import com.mall.api.user.vo.WechatPhoneBindVO;
import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.common.security.CurrentUser;
import com.mall.user.service.UserProfileService;
import com.mall.user.service.WechatPhoneBindingService;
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
    private final WechatPhoneBindingService wechatPhoneBindingService;

    public UserProfileController(final UserProfileService userProfileService,
            final WechatPhoneBindingService wechatPhoneBindingService) {
        this.userProfileService = userProfileService;
        this.wechatPhoneBindingService = wechatPhoneBindingService;
    }

    @GetMapping("/receivers")
    public Result<PageResult<UserPickupPersonDTO>> pageReceivers(@Valid final UserProfileQueryVO query) {
        return Result.success(userProfileService.pageReceivers(CurrentUser.requireId(), query));
    }

    @PostMapping("/receivers")
    public Result<UserPickupPersonDTO> createReceiver(@Valid @RequestBody final UserPickupPersonVO request) {
        return Result.success(userProfileService.createReceiver(CurrentUser.requireId(), request));
    }

    @PutMapping("/receivers/{id}")
    public Result<UserPickupPersonDTO> updateReceiver(
            @PathVariable final Long id,
            @Valid @RequestBody final UserPickupPersonVO request) {
        return Result.success(userProfileService.updateReceiver(id, CurrentUser.requireId(), request));
    }

    @DeleteMapping("/receivers/{id}")
    public Result<Boolean> deleteReceiver(@PathVariable final Long id, @Valid final UserProfileQueryVO query) {
        return Result.success(userProfileService.deleteReceiver(id, CurrentUser.requireId()));
    }

    @PutMapping("/receivers/{id}/default")
    public Result<Boolean> setDefaultReceiver(@PathVariable final Long id, @Valid @RequestBody final UserProfileQueryVO request) {
        return Result.success(userProfileService.setDefaultReceiver(id, CurrentUser.requireId()));
    }

    @GetMapping("/station-applies")
    public Result<PageResult<UserStationApplyDTO>> pageStationApplies(@Valid final UserProfileQueryVO query) {
        return Result.success(userProfileService.pageStationApplies(CurrentUser.requireId(), query));
    }

    @GetMapping("/station-applies/latest")
    public Result<UserStationApplyDTO> getLatestStationApply(@Valid final UserProfileQueryVO query) {
        return Result.success(userProfileService.getLatestStationApply(CurrentUser.requireId(), query));
    }

    @PostMapping("/station-applies")
    public Result<UserStationApplyDTO> submitStationApply(@Valid @RequestBody final UserStationApplyVO request) {
        return Result.success(userProfileService.submitStationApply(CurrentUser.requireId(), request));
    }

    @GetMapping("/account/security-summary")
    public Result<UserAccountSecurityDTO> getAccountSecuritySummary(@Valid final UserProfileQueryVO query) {
        return Result.success(userProfileService.getAccountSecuritySummary(CurrentUser.requireId(), query));
    }

    @GetMapping("/profile")
    public Result<UserProfileDTO> getUserProfile(@Valid final UserProfileQueryVO query) {
        return Result.success(userProfileService.getUserProfile(CurrentUser.requireId(), query));
    }

    @PostMapping("/account/cancel")
    public Result<Boolean> cancelAccount(@Valid @RequestBody final UserProfileQueryVO request) {
        return Result.success(userProfileService.cancelAccount(CurrentUser.requireId(), request));
    }

    @PostMapping("/account/wechat-phone")
    public Result<String> bindWechatPhone(@Valid @RequestBody final WechatPhoneBindVO request) {
        return Result.success(wechatPhoneBindingService.bind(CurrentUser.requireId(), request.getCode()));
    }
}
