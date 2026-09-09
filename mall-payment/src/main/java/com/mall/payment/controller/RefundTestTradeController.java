package com.mall.payment.controller;

import com.mall.api.payment.dto.RefundTradeDTO;
import com.mall.api.payment.vo.RefundExecuteVO;
import com.mall.common.result.Result;
import com.mall.payment.service.PaymentCommandService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Simulation-only refund result endpoint. It is absent outside the test profile. */
@Profile("test")
@RestController
@RequestMapping("/api/payment/refunds")
public class RefundTestTradeController {
    private final PaymentCommandService paymentCommandService;

    public RefundTestTradeController(final PaymentCommandService paymentCommandService) {
        this.paymentCommandService = paymentCommandService;
    }

    @PostMapping("/{id}/execute")
    @PreAuthorize("hasAuthority('payment:refund:execute')")
    public Result<RefundTradeDTO> executeRefund(@PathVariable final Long id,
            @Valid @RequestBody(required = false) final RefundExecuteVO request) {
        return Result.success(paymentCommandService.executeRefund(id, request));
    }
}
