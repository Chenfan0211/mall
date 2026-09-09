package com.mall.payment.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.payment.service.impl.HmacPaymentChannelVerifier;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PaymentChannelVerifierTest {

    @Test
    void hmacSignature_acceptsCanonicalPayload() {
        final HmacPaymentChannelVerifier verifier = new HmacPaymentChannelVerifier("unit-secret", 300);
        final PaymentCallbackVO callback = callback(Instant.now().getEpochSecond());
        callback.setSignature(verifier.sign(callback));

        assertTrue(verifier.verify(callback));
    }

    @Test
    void hmacSignature_rejectsTamperedAmount() {
        final HmacPaymentChannelVerifier verifier = new HmacPaymentChannelVerifier("unit-secret", 300);
        final PaymentCallbackVO callback = callback(Instant.now().getEpochSecond());
        callback.setSignature(verifier.sign(callback));
        callback.setPayAmount(new BigDecimal("11.00"));

        assertFalse(verifier.verify(callback));
    }

    @Test
    void hmacSignature_rejectsExpiredTimestamp() {
        final HmacPaymentChannelVerifier verifier = new HmacPaymentChannelVerifier("unit-secret", 300);
        final PaymentCallbackVO callback = callback(Instant.now().minusSeconds(301).getEpochSecond());
        callback.setSignature(verifier.sign(callback));

        assertFalse(verifier.verify(callback));
    }

    private PaymentCallbackVO callback(final long timestamp) {
        final PaymentCallbackVO callback = new PaymentCallbackVO();
        callback.setPayNo("PAY_1");
        callback.setTradeStatus(30L);
        callback.setChannelTradeNo("WX_1");
        callback.setPayAmount(new BigDecimal("10.00"));
        callback.setTimestamp(timestamp);
        callback.setNonce("nonce-1");
        return callback;
    }

}
