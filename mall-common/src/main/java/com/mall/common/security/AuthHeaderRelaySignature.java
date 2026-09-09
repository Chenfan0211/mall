package com.mall.common.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

/** Canonical digest of the identity headers relayed from the gateway. */
public final class AuthHeaderRelaySignature {
    private AuthHeaderRelaySignature() { }

    public static String identityDigest(final Map<String, String> headers) {
        final StringBuilder canonical = new StringBuilder();
        headers.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .forEach(entry -> canonical.append(entry.getKey()).append('=').append(
                        entry.getValue() == null ? "" : entry.getValue()).append('\n'));
        try {
            final byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            final StringBuilder hex = new StringBuilder(digest.length * 2);
            for (final byte value : digest) {
                hex.append(Character.forDigit((value >>> 4) & 0x0f, 16));
                hex.append(Character.forDigit(value & 0x0f, 16));
            }
            return hex.toString();
        } catch (final Exception ex) {
            throw new IllegalStateException("身份头摘要计算失败", ex);
        }
    }
}
