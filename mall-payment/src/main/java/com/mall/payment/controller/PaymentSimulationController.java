package com.mall.payment.controller;

import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.common.result.Result;
import com.mall.payment.service.PaymentCommandService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 仅测试 profile 注册的模拟支付回调，生产不会创建该 Bean。 */
@Profile("test")
@RestController
@RequestMapping("/api/payment/trades")
public class PaymentSimulationController {
    private final PaymentCommandService paymentCommandService;

    public PaymentSimulationController(final PaymentCommandService paymentCommandService) {
        this.paymentCommandService = paymentCommandService;
    }

    @PostMapping("/callback")
    public Result<PaymentTradeDTO> callback(@Valid @RequestBody final PaymentCallbackVO request) {
        return Result.success(paymentCommandService.handleCallback(request));
    }
}
