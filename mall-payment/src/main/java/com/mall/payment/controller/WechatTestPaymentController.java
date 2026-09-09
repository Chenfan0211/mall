package com.mall.payment.controller;

import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.dto.WechatPrepayDTO;
import com.mall.api.payment.vo.WechatPrepayRequestVO;
import com.mall.common.result.Result;
import com.mall.common.security.CurrentUser;
import com.mall.payment.service.WechatPaymentService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 仅测试 profile 注册的旧微信支付入口，生产环境不会创建该 Bean。 */
@Profile("test")
@RestController
@RequestMapping("/api/payment/wechat")
public class WechatTestPaymentController {
    private final WechatPaymentService service;

    public WechatTestPaymentController(final WechatPaymentService service) {
        this.service = service;
    }

    @PostMapping("/prepay")
    @PreAuthorize("hasAuthority('user:payment:create')")
    public Result<WechatPrepayDTO> prepay(@Valid @RequestBody final WechatPrepayRequestVO request) {
        return Result.success(service.prepay(request));
    }

    @GetMapping("/trades/{payNo}")
    public Result<PaymentTradeDTO> query(@PathVariable final String payNo) {
        return Result.success(service.queryForUser(payNo, CurrentUser.requireId()));
    }
}
