package com.mall.payment.controller;

import com.mall.api.payment.dto.PaymentTradeDTO;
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
    private final com.mall.payment.service.WechatPaymentService wechatPaymentService;
    @org.springframework.beans.factory.annotation.Value("${mall.security.environment-mode:PROD}")
    private String environmentMode;

    public PaymentTradeController(
            final PaymentTradeService paymentTradeService,
            final com.mall.payment.service.PaymentCommandService paymentCommandService,
            final com.mall.payment.service.WechatPaymentService wechatPaymentService) {
        this.paymentTradeService = paymentTradeService;
        this.paymentCommandService = paymentCommandService;
        this.wechatPaymentService = wechatPaymentService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('payment:trade:view')")
    public Result<PageResult<PaymentTradeDTO>> pageTrades(@Valid final PaymentTradeQueryVO query) {
        final PageResult<PaymentTradeDTO> page = paymentTradeService.pageTrades(query);
        page.getList().forEach(this::withEnvironmentMode);
        return Result.success(page);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('payment:trade:view')")
    public Result<PaymentTradeDTO> getTrade(@PathVariable final Long id) {
        return Result.success(withEnvironmentMode(paymentTradeService.getTrade(id)));
    }

    @PostMapping("/{payNo}/cancel")
    @PreAuthorize("hasAuthority('payment:trade:cancel')")
    public Result<PaymentTradeDTO> cancel(@PathVariable final String payNo,
            @RequestBody final java.util.Map<String, String> request) {
        final String idempotentKey = request == null ? null : request.get("idempotentKey");
        return Result.success(withEnvironmentMode(paymentCommandService.cancel(payNo, idempotentKey)));
    }

    /** Signed service-to-service command used by mall-job timeout compensation. */
    @PostMapping("/{payNo}/internal/cancel")
    @PreAuthorize("hasAuthority('payment:trade:cancel-internal')")
    public Result<PaymentTradeDTO> internalCancel(@PathVariable final String payNo,
            @RequestBody final java.util.Map<String, String> request) {
        final String idempotentKey = request == null ? null : request.get("idempotentKey");
        return Result.success(withEnvironmentMode(paymentCommandService.cancel(payNo, idempotentKey)));
    }

    /** Signed service-to-service payment-channel query compensation used by mall-job. */
    @PostMapping("/{payNo}/internal/reconcile")
    @PreAuthorize("hasAuthority('payment:trade:reconcile-internal')")
    public Result<PaymentTradeDTO> internalReconcile(@PathVariable final String payNo) {
        return Result.success(withEnvironmentMode(wechatPaymentService.reconcile(payNo)));
    }

    private PaymentTradeDTO withEnvironmentMode(final PaymentTradeDTO result) {
        if (result != null) {
            result.setEnvironmentMode(environmentMode);
        }
        return result;
    }
}
