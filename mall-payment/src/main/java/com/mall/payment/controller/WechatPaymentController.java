package com.mall.payment.controller;

import com.mall.api.payment.vo.WechatNotifyVO;
import com.mall.payment.service.WechatPaymentService;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@Profile("prod")
@RestController
@RequestMapping("/api/payment/wechat")
public class WechatPaymentController {
    private final WechatPaymentService service;
    public WechatPaymentController(final WechatPaymentService service) {
        this.service = service;
    }

    @PostMapping("/transactions/notify")
    public java.util.Map<String, String> transactionNotify(
            @RequestHeader(value = "Wechatpay-Serial", required = false) final String serialNo,
            @RequestHeader(value = "Wechatpay-Signature", required = false) final String signature,
            @RequestHeader(value = "Wechatpay-Timestamp", required = false) final String timestamp,
            @RequestHeader(value = "Wechatpay-Nonce", required = false) final String nonce,
            @RequestBody final String body) {
        service.notify(notifyRequest(serialNo, signature, timestamp, nonce, body));
        return java.util.Map.of("code", "SUCCESS", "message", "成功");
    }

    @PostMapping("/refunds/notify")
    public java.util.Map<String, String> refundNotify(
            @RequestHeader(value = "Wechatpay-Serial", required = false) final String serialNo,
            @RequestHeader(value = "Wechatpay-Signature", required = false) final String signature,
            @RequestHeader(value = "Wechatpay-Timestamp", required = false) final String timestamp,
            @RequestHeader(value = "Wechatpay-Nonce", required = false) final String nonce,
            @RequestBody final String body) {
        service.refundNotify(notifyRequest(serialNo, signature, timestamp, nonce, body));
        return java.util.Map.of("code", "SUCCESS", "message", "成功");
    }

    private WechatNotifyVO notifyRequest(final String serialNo, final String signature,
            final String timestamp, final String nonce, final String body) {
        final WechatNotifyVO request = new WechatNotifyVO();
        request.setSerialNo(serialNo);
        request.setSignature(signature);
        request.setTimestamp(timestamp);
        request.setNonce(nonce);
        request.setBody(body);
        return request;
    }
}
