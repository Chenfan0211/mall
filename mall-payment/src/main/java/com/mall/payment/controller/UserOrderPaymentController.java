package com.mall.payment.controller;

import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.dto.WechatPrepayDTO;
import com.mall.api.payment.vo.WechatPrepayRequestVO;
import com.mall.common.result.Result;
import com.mall.common.security.CurrentUser;
import com.mall.payment.service.WechatPaymentService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** User-facing payment commands are hosted by the Settlement aggregate. */
@RestController
@RequestMapping("/api/user/orders")
public class UserOrderPaymentController {
    private final WechatPaymentService paymentService;
    @org.springframework.beans.factory.annotation.Value("${mall.security.environment-mode:PROD}")
    private String environmentMode;

    public UserOrderPaymentController(final WechatPaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/{orderId}/payments")
    @PreAuthorize("hasAuthority('user:payment:create')")
    public Result<WechatPrepayDTO> prepay(@PathVariable final Long orderId,
            @Valid @RequestBody final WechatPrepayRequestVO request) {
        return Result.success(paymentService.prepayForOrder(orderId, request));
    }

    @GetMapping("/{orderId}/payments/{payNo}")
    @PreAuthorize("hasAuthority('user:payment:view')")
    public Result<PaymentTradeDTO> query(@PathVariable final Long orderId,
            @PathVariable final String payNo) {
        final PaymentTradeDTO result = paymentService.queryForUser(orderId, payNo, CurrentUser.requireId());
        if (result != null) {
            result.setEnvironmentMode(environmentMode);
        }
        return Result.success(result);
    }
}
