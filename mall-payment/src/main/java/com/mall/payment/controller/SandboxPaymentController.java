package com.mall.payment.controller;

import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.vo.SandboxPaymentConfirmVO;
import com.mall.common.result.Result;
import com.mall.payment.service.SandboxPaymentConfirmationService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Profile("sandbox")
@RestController
@RequestMapping("/api/user/orders")
public class SandboxPaymentController {

    private final SandboxPaymentConfirmationService service;

    public SandboxPaymentController(final SandboxPaymentConfirmationService service) {
        this.service = service;
    }

    @PostMapping("/{orderId}/payments/{payNo}/sandbox-confirm")
    @PreAuthorize("hasAuthority('user:payment:create')")
    public Result<PaymentTradeDTO> confirm(@PathVariable final Long orderId,
            @PathVariable final String payNo,
            @Valid @RequestBody final SandboxPaymentConfirmVO request) {
        return Result.success(service.confirm(orderId, payNo, request));
    }
}
