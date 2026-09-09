package com.mall.common.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class InternalServiceRequestSignerTest {

    private static final String SECRET = "round5-test-internal-secret-32-bytes";

    @Test
    void signature_bindsServicePurposeMethodPathTimestampNonceAndBodyDigest() {
        final InternalServiceRequestSigner signer = new InternalServiceRequestSigner(SECRET);
        final long timestamp = 1_788_050_000_000L;
        final String nonce = "nonce-001";
        final String bodyDigest = signer.sha256(
                "{\"afterSaleId\":900101,\"qty\":2}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        final String signature = signer.sign("mall-user", "trade.aftersale.reserve", "POST",
                "/api/trade/order-items/762001/aftersale-reservations", timestamp, nonce, bodyDigest);

        assertTrue(signer.verify(signature, "mall-user", "trade.aftersale.reserve", "POST",
                "/api/trade/order-items/762001/aftersale-reservations", timestamp, nonce, bodyDigest));
        assertFalse(signer.verify(signature, "mall-payment", "trade.aftersale.reserve", "POST",
                "/api/trade/order-items/762001/aftersale-reservations", timestamp, nonce, bodyDigest));
        assertFalse(signer.verify(signature, "mall-user", "trade.aftersale.release", "POST",
                "/api/trade/order-items/762001/aftersale-reservations", timestamp, nonce, bodyDigest));
        assertFalse(signer.verify(signature, "mall-user", "trade.aftersale.reserve", "POST",
                "/api/trade/order-items/762002/aftersale-reservations", timestamp, nonce, bodyDigest));
        final String tamperedBodyDigest = signer.sha256(
                "{\"afterSaleId\":900101,\"qty\":3}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertFalse(signer.verify(signature, "mall-user", "trade.aftersale.reserve", "POST",
                "/api/trade/order-items/762001/aftersale-reservations", timestamp, nonce,
                tamperedBodyDigest));
        assertFalse(new InternalServiceRequestSigner("different-round5-test-secret-32-bytes")
                .verify(signature, "mall-user", "trade.aftersale.reserve", "POST",
                        "/api/trade/order-items/762001/aftersale-reservations", timestamp, nonce, bodyDigest));
    }
}
