package com.mall.operation.mq;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.common.security.MallLoginUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/operation/event-recoveries")
public class EventRecoveryController {

    private final EventRecoveryService recoveryService;

    public EventRecoveryController(final EventRecoveryService recoveryService) {
        this.recoveryService = recoveryService;
    }

    @PostMapping("/outbox/{id}")
    @PreAuthorize("hasAuthority('operation:event-recovery:execute')")
    public Result<EventRecoveryService.RecoveryResult> recoverOutbox(
            @PathVariable final Long id, @Valid @RequestBody final EventRecoveryRequest request) {
        final MallLoginUser operator = currentOperator();
        return toResult(recoveryService.recoverOutbox(
                id, request.reason(), operator.getAccountId(), operator.getUsername()));
    }

    @PostMapping("/consumes/{id}")
    @PreAuthorize("hasAuthority('operation:event-recovery:execute')")
    public Result<EventRecoveryService.RecoveryResult> recoverConsume(
            @PathVariable final Long id, @Valid @RequestBody final EventRecoveryRequest request) {
        final MallLoginUser operator = currentOperator();
        return toResult(recoveryService.recoverConsume(
                id, request.reason(), operator.getAccountId(), operator.getUsername()));
    }

    private static Result<EventRecoveryService.RecoveryResult> toResult(
            final EventRecoveryService.RecoveryResult result) {
        return result.success() ? Result.success(result) : Result.fail(CommonErrorCode.CONFLICT, result.message());
    }

    private static MallLoginUser currentOperator() {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof MallLoginUser loginUser)
                || loginUser.getAccountId() == null) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
        }
        return loginUser;
    }
}
