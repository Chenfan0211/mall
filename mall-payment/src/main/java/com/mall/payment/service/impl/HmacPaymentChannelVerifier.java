package com.mall.payment.service.impl;

import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.payment.service.PaymentChannelVerifier;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Default callback verifier. Real channel credentials must be supplied by deployment configuration. */
public class HmacPaymentChannelVerifier implements PaymentChannelVerifier {

    private final String secret;
    private final long timestampToleranceSeconds;

    public HmacPaymentChannelVerifier(final String secret, final long timestampToleranceSeconds) {
        this.secret = secret == null ? "" : secret;
        this.timestampToleranceSeconds = timestampToleranceSeconds;
    }

    public HmacPaymentChannelVerifier(final String secret) {
        this(secret, 300L);
    }

    @Override
    public boolean verify(final PaymentCallbackVO callback) {
        if (callback == null || callback.getTimestamp() == null
                || callback.getTimestamp() <= 0 || callback.getNonce() == null
                || callback.getNonce().isBlank() || callback.getSignature() == null
                || callback.getSignature().isBlank() || secret.isBlank()
                || callback.getPayNo() == null || callback.getPayNo().isBlank()
                || callback.getTradeStatus() == null
                || callback.getChannelTradeNo() == null || callback.getChannelTradeNo().isBlank()
                || callback.getPayAmount() == null
                || callback.getPayAmount().signum() <= 0) {
            return false;
        }
        final long timestamp = callback.getTimestamp() > 100_000_000_000L
                ? callback.getTimestamp() / 1000L : callback.getTimestamp();
        final long now = java.time.Instant.now().getEpochSecond();
        final long age = now - timestamp;
        // Future-dated notifications are never accepted: otherwise a forged timestamp
        // can remain valid for the whole tolerance window after the clock catches up.
        if (age < 0 || age > timestampToleranceSeconds) {
            return false;
        }
        final String expected = hmacHex(canonicalPayload(callback));
        final String signature = callback.getSignature().trim();
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII), signature.toLowerCase(java.util.Locale.ROOT).getBytes(StandardCharsets.US_ASCII))
                || MessageDigest.isEqual(Base64.getEncoder().encodeToString(hexToBytes(expected)).getBytes(StandardCharsets.US_ASCII), signature.getBytes(StandardCharsets.US_ASCII));
    }

    public String sign(final PaymentCallbackVO callback) {
        return hmacHex(canonicalPayload(callback));
    }

    public String canonicalPayload(final PaymentCallbackVO callback) {
        return String.join("|", value(callback.getPayNo()), value(callback.getTradeStatus()),
                value(callback.getChannelTradeNo()), value(callback.getPayAmount()),
                value(callback.getTimestamp()), value(callback.getNonce()));
    }

    private String hmacHex(final String payload) {
        try {
            final Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            final byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            final StringBuilder result = new StringBuilder(digest.length * 2);
            for (final byte value : digest) {
                result.append(String.format("%02x", value));
            }
            return result.toString();
        } catch (final Exception exception) {
            throw new IllegalStateException("无法计算支付回调签名", exception);
        }
    }

    private byte[] hexToBytes(final String value) {
        final byte[] bytes = new byte[value.length() / 2];
        for (int index = 0; index < bytes.length; index++) {
            bytes[index] = (byte) Integer.parseInt(value.substring(index * 2, index * 2 + 2), 16);
        }
        return bytes;
    }

    private String value(final Object value) { return value == null ? "" : String.valueOf(value); }
}
