package com.mall.payment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mall.api.payment.dto.WechatPrepayDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.vo.WechatPrepayRequestVO;
import com.mall.payment.entity.PayTrade;
import com.mall.payment.mapper.PayTradeMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class SandboxWechatPaymentGatewayTest {

    @Test
    void prepayAndQueryUsePersistedTradeAmountAndStableSandboxChannel() {
        final PayTradeMapper mapper = mock(PayTradeMapper.class);
        final PayTrade trade = trade("PAY-100", 10L);
        when(mapper.selectOne(any())).thenReturn(trade);
        final WechatPaymentGateway gateway = new SandboxWechatPaymentGateway(mapper);
        final WechatPrepayRequestVO request = new WechatPrepayRequestVO();
        request.setIdempotentKey("sandbox-prepay-1");

        final WechatPrepayDTO prepay = gateway.createPrepay("PAY-100", "sandbox:buyer-a", request);
        final PaymentCallbackVO query = gateway.query("PAY-100");

        assertEquals(99L, gateway.channelType());
        assertEquals("SANDBOX", prepay.getChannelMode());
        assertEquals(new BigDecimal("12.34"), prepay.getPayAmount());
        assertEquals("PAY-100", prepay.getPayNo());
        assertEquals("SBX-PAY-100", query.getChannelTradeNo());
        assertEquals(10L, query.getTradeStatus());
        assertEquals(new BigDecimal("12.34"), query.getPayAmount());
    }

    @Test
    void refundSubmitAndQueryReturnSameStableSandboxRefundFlow() {
        final WechatPaymentGateway gateway = new SandboxWechatPaymentGateway(mock(PayTradeMapper.class));
        final WechatPaymentGateway.RefundRequest request = new WechatPaymentGateway.RefundRequest(
                "RF-100", "PAY-100", new BigDecimal("2.34"), new BigDecimal("12.34"),
                "售后退款", null);

        final WechatPaymentGateway.RefundSubmission submitted = gateway.submitRefund(request);
        final WechatPaymentGateway.RefundSubmission queried = gateway.queryRefund("RF-100");

        assertEquals(WechatPaymentGateway.RefundSubmission.Status.SUCCESS, submitted.status());
        assertEquals("SBX-RF-RF-100", submitted.channelRefundNo());
        assertEquals(submitted, queried);
    }

    private PayTrade trade(final String payNo, final Long status) {
        final PayTrade trade = new PayTrade();
        trade.setPayNo(payNo);
        trade.setOrderId(100L);
        trade.setOrderNo("ORD-100");
        trade.setChannelType(99L);
        trade.setPayAmount(new BigDecimal("12.34"));
        trade.setTradeStatus(status);
        return trade;
    }
}
