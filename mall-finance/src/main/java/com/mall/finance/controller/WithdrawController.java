package com.mall.finance.controller;

import com.mall.api.finance.dto.DepositRecordDTO;
import com.mall.api.finance.dto.WithdrawApplyDTO;
import com.mall.api.finance.vo.DepositRecordQueryVO;
import com.mall.api.finance.vo.WithdrawApplyQueryVO;
import com.mall.api.finance.vo.WithdrawAuditVO;
import com.mall.api.finance.vo.WithdrawPayVO;
import com.mall.api.finance.command.WithdrawApplyCommand;
import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.finance.service.WithdrawService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/finance/withdraws")
public class WithdrawController {

    private final WithdrawService withdrawService;

    public WithdrawController(final WithdrawService withdrawService) {
        this.withdrawService = withdrawService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('finance:withdraw:view')")
    public Result<PageResult<WithdrawApplyDTO>> pageWithdrawApplies(@Valid final WithdrawApplyQueryVO query) {
        return Result.success(withdrawService.pageWithdrawApplies(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('finance:withdraw:view')")
    public Result<WithdrawApplyDTO> getWithdrawApply(@PathVariable final Long id) {
        return Result.success(withdrawService.getWithdrawApply(id));
    }

    /** Station workbench command; Finance remains the transactional owner. */
    @PostMapping
    @PreAuthorize("hasAuthority('station:withdraw:apply')")
    public Result<WithdrawApplyDTO> applyWithdraw(@RequestBody final WithdrawApplyCommand command) {
        return Result.success(withdrawService.applyWithdraw(command));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('station:withdraw:cancel')")
    public Result<WithdrawApplyDTO> cancelWithdraw(@PathVariable final Long id) {
        return Result.success(withdrawService.cancelWithdraw(id));
    }

    @PostMapping("/{id}/audit")
    @PreAuthorize("hasAuthority('finance:withdraw:approve')")
    public Result<WithdrawApplyDTO> auditWithdraw(@PathVariable final Long id,
            @Valid @RequestBody final WithdrawAuditVO request) {
        return Result.success(withdrawService.auditWithdraw(id, request));
    }

    @PostMapping("/{id}/pay")
    @PreAuthorize("hasAuthority('finance:withdraw:pay')")
    public Result<WithdrawApplyDTO> executeWithdraw(@PathVariable final Long id,
            @Valid @RequestBody final WithdrawPayVO request) {
        return Result.success(withdrawService.executeWithdraw(id, request));
    }

    @GetMapping("/deposits")
    @PreAuthorize("hasAuthority('finance:deposit:view')")
    public Result<PageResult<DepositRecordDTO>> pageDepositRecords(@Valid final DepositRecordQueryVO query) {
        return Result.success(withdrawService.pageDepositRecords(query));
    }

    @GetMapping("/deposits/{id}")
    @PreAuthorize("hasAuthority('finance:deposit:view')")
    public Result<DepositRecordDTO> getDepositRecord(@PathVariable final Long id) {
        return Result.success(withdrawService.getDepositRecord(id));
    }
}
