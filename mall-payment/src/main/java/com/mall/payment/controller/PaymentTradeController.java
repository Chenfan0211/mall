package com.mall.payment.controller;

import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.vo.PaymentTradeQueryVO;
import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.payment.service.PaymentTradeService;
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
@RequestMapping("/api/payment/trades")
public class PaymentTradeController {

    private final PaymentTradeService paymentTradeService;
    private final com.mall.payment.service.PaymentCommandService paymentCommandService;

    public PaymentTradeController(
            final PaymentTradeService paymentTradeService,
            final com.mall.payment.service.PaymentCommandService paymentCommandService) {
        this.paymentTradeService = paymentTradeService;
        this.paymentCommandService = paymentCommandService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('payment:trade:view')")
    public Result<PageResult<PaymentTradeDTO>> pageTrades(@Valid final PaymentTradeQueryVO query) {
        return Result.success(paymentTradeService.pageTrades(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('payment:trade:view')")
    public Result<PaymentTradeDTO> getTrade(@PathVariable final Long id) {
        return Result.success(paymentTradeService.getTrade(id));
    }

    @PostMapping("/callback")
    public Result<PaymentTradeDTO> callback(@Valid @RequestBody final PaymentCallbackVO request) {
        return Result.success(paymentCommandService.handleCallback(request));
    }

    @PostMapping("/{payNo}/cancel")
    @PreAuthorize("hasAuthority('payment:trade:cancel')")
    public Result<PaymentTradeDTO> cancel(@PathVariable final String payNo,
            @RequestBody final java.util.Map<String, String> request) {
        final String idempotentKey = request == null ? null : request.get("idempotentKey");
        return Result.success(paymentCommandService.cancel(payNo, idempotentKey));
    }
}
