package com.mall.payment.controller;

import com.mall.api.payment.dto.RefundTradeDTO;
import com.mall.api.payment.vo.RefundTradeQueryVO;
import com.mall.api.payment.vo.RefundCreateVO;
import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.payment.service.RefundTradeService;
import com.mall.payment.service.RefundRecoveryService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/payment/refunds")
public class RefundTradeController {

    private final RefundTradeService refundTradeService;
    private final com.mall.payment.service.PaymentCommandService paymentCommandService;
    private final RefundRecoveryService refundRecoveryService;
    @Value("${mall.security.environment-mode:PROD}")
    private String environmentMode;

    public RefundTradeController(
            final RefundTradeService refundTradeService,
            final com.mall.payment.service.PaymentCommandService paymentCommandService,
            final RefundRecoveryService refundRecoveryService) {
        this.refundTradeService = refundTradeService;
        this.paymentCommandService = paymentCommandService;
        this.refundRecoveryService = refundRecoveryService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('payment:refund:view')")
    public Result<PageResult<RefundTradeDTO>> pageRefunds(@Valid final RefundTradeQueryVO query) {
        final PageResult<RefundTradeDTO> page = refundTradeService.pageRefunds(query);
        page.getList().forEach(this::withEnvironmentMode);
        return Result.success(page);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('payment:refund:view')")
    public Result<RefundTradeDTO> getRefund(@PathVariable final Long id) {
        return Result.success(withEnvironmentMode(refundTradeService.getRefund(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('payment:refund:create')")
    public Result<RefundTradeDTO> createRefund(@Valid @RequestBody final RefundCreateVO request) {
        return Result.success(withEnvironmentMode(paymentCommandService.createRefund(request)));
    }

    @PostMapping("/after-sales/{afterSaleId}/retry")
    @PreAuthorize("hasAuthority('payment:refund:retry')")
    public Result<RefundTradeDTO> retryRefund(@PathVariable final Long afterSaleId,
            @RequestBody final RefundCreateVO request) {
        final String idempotentKey = request == null ? null : request.getIdempotentKey();
        return Result.success(withEnvironmentMode(paymentCommandService.retryRefund(afterSaleId, idempotentKey)));
    }

    /** Signed mall-job command; scanning and transitions stay in the Payment domain. */
    @PostMapping("/internal/recover")
    @PreAuthorize("hasAuthority('payment:refund:recover-internal')")
    public Result<Integer> recover(@RequestBody final java.util.Map<String, String> request) {
        final String idempotentKey = request == null ? null : request.get("idempotentKey");
        return Result.success(refundRecoveryService.recover(idempotentKey));
    }

    private RefundTradeDTO withEnvironmentMode(final RefundTradeDTO result) {
        if (result != null) {
            result.setEnvironmentMode(environmentMode);
        }
        return result;
    }

}
