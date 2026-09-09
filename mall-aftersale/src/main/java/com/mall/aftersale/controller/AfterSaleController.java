package com.mall.aftersale.controller;

import com.mall.aftersale.service.AfterSaleService;
import com.mall.api.aftersale.dto.AfterSaleAuditLogDTO;
import com.mall.api.aftersale.dto.AfterSaleDTO;
import com.mall.api.aftersale.vo.AfterSaleQueryVO;
import com.mall.api.aftersale.vo.AfterSaleRefundVO;
import com.mall.api.aftersale.vo.AfterSaleReservationReceiptVO;
import com.mall.api.aftersale.vo.RefundResultVO;
import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/aftersale/after-sales")
public class AfterSaleController {

    private final AfterSaleService afterSaleService;

    public AfterSaleController(final AfterSaleService afterSaleService) {
        this.afterSaleService = afterSaleService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('aftersale:after-sale:view')")
    public Result<PageResult<AfterSaleDTO>> pageAfterSales(@Valid final AfterSaleQueryVO query) {
        return Result.success(afterSaleService.pageAfterSales(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('aftersale:after-sale:view')")
    public Result<AfterSaleDTO> getAfterSale(@PathVariable final Long id) {
        return Result.success(afterSaleService.getAfterSale(id));
    }

    @GetMapping("/{id}/audit-logs")
    @PreAuthorize("hasAuthority('aftersale:audit-log:view')")
    public Result<List<AfterSaleAuditLogDTO>> listAuditLogs(@PathVariable final Long id) {
        return Result.success(afterSaleService.listAuditLogs(id));
    }

    @PostMapping("/{id}/audit")
    @PreAuthorize("hasAuthority('aftersale:audit:approve')")
    public Result<AfterSaleDTO> approveAfterSale(@PathVariable final Long id) {
        return Result.success(afterSaleService.approveAfterSale(id));
    }

    @PatchMapping("/{id}/audit")
    @PreAuthorize("hasAuthority('aftersale:audit:reject')")
    public Result<AfterSaleDTO> rejectAfterSale(@PathVariable final Long id) {
        return Result.success(afterSaleService.rejectAfterSale(id));
    }

    @PostMapping("/{id}/refund")
    @PreAuthorize("hasAuthority('aftersale:refund:execute')")
    public Result<AfterSaleDTO> requestRefund(@PathVariable final Long id,
            @Valid @RequestBody final AfterSaleRefundVO request) {
        return Result.success(afterSaleService.requestRefund(id, request));
    }

    @PostMapping("/{id}/refund/retry")
    @PreAuthorize("hasAuthority('aftersale:refund:retry')")
    public Result<AfterSaleDTO> retryRefund(@PathVariable final Long id,
            @Valid @RequestBody final AfterSaleRefundVO request) {
        return Result.success(afterSaleService.retryRefund(id, request));
    }

    @PostMapping("/{id}/reservation-receipt")
    @PreAuthorize("hasAuthority('aftersale:reservation-receipt:record')")
    public Result<AfterSaleDTO> recordReservationReceipt(@PathVariable final Long id,
            @Valid @RequestBody final AfterSaleReservationReceiptVO request) {
        return Result.success(afterSaleService.recordReservationReceipt(id, request));
    }

    @PostMapping("/internal/after-sales/{id}/refund-result")
    @PreAuthorize("hasAuthority('aftersale:refund:callback')")
    public Result<AfterSaleDTO> refundResult(@PathVariable final Long id,
            @Valid @RequestBody final RefundResultVO request) {
        return Result.success(afterSaleService.markRefundResult(id, request.getRefundNo(), request.getSuccess(),
                request.getFailReason()));
    }
}
