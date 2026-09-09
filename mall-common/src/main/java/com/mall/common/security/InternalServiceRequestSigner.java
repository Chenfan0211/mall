package com.mall.common.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.util.StringUtils;

public final class InternalServiceRequestSigner {

    private static final String HMAC_SHA_256 = "HmacSHA256";
    private final byte[] secret;

    public InternalServiceRequestSigner(final String secret) {
        this.secret = StringUtils.hasText(secret)
                ? secret.getBytes(StandardCharsets.UTF_8)
                : new byte[0];
    }

    public String sign(final String service, final String purpose, final String method,
            final String path, final long timestamp, final String nonce, final String bodySha256) {
        if (secret.length == 0) {
            throw new IllegalStateException("内部服务认证密钥未配置");
        }
        try {
            final Mac mac = Mac.getInstance(HMAC_SHA_256);
            mac.init(new SecretKeySpec(secret, HMAC_SHA_256));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(
                    mac.doFinal(canonical(service, purpose, method, path, timestamp, nonce, bodySha256)
                            .getBytes(StandardCharsets.UTF_8)));
        } catch (final Exception ex) {
            throw new IllegalStateException("内部服务请求签名失败", ex);
        }
    }

    public boolean verify(final String signature, final String service, final String purpose,
            final String method, final String path, final long timestamp, final String nonce,
            final String bodySha256) {
        if (secret.length == 0 || !StringUtils.hasText(signature)) {
            return false;
        }
        final String expected = sign(service, purpose, method, path, timestamp, nonce, bodySha256);
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                signature.getBytes(StandardCharsets.US_ASCII));
    }

    private String canonical(final String service, final String purpose, final String method,
            final String path, final long timestamp, final String nonce, final String bodySha256) {
        return String.join("\n", safe(service), safe(purpose), safe(method).toUpperCase(),
                safe(path), String.valueOf(timestamp), safe(nonce), safe(bodySha256));
    }

    public String sha256(final byte[] body) {
        try {
            final byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(body == null ? new byte[0] : body);
            final StringBuilder value = new StringBuilder(digest.length * 2);
            for (final byte current : digest) {
                value.append(Character.forDigit((current >>> 4) & 0x0f, 16));
                value.append(Character.forDigit(current & 0x0f, 16));
            }
            return value.toString();
        } catch (final Exception ex) {
            throw new IllegalStateException("内部服务请求摘要失败", ex);
        }
    }

    private String safe(final String value) {
        return value == null ? "" : value;
    }
}
