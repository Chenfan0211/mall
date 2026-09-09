package com.mall.payment.service.impl;

/** Explicitly named alias for the default HMAC-SHA256 payment channel verifier. */
public class HmacSha256PaymentChannelVerifier extends HmacPaymentChannelVerifier {

    public HmacSha256PaymentChannelVerifier(final String secret, final long timestampToleranceSeconds) {
        super(secret, timestampToleranceSeconds);
    }

    public HmacSha256PaymentChannelVerifier(final String secret) {
        super(secret);
    }
}
