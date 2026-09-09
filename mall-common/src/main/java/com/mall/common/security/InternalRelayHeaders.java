package com.mall.common.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StringUtils;

/** Adds the gateway relay signature to an internal HTTP request. */
public final class InternalRelayHeaders {
    private static final String SERVICE = "mall-gateway";
    private static final String PURPOSE = "gateway-auth-relay";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().findAndRegisterModules();

    private InternalRelayHeaders() { }

    public static void apply(final HttpHeaders headers, final String method, final String path,
            final String body, final String secret) {
        if (!StringUtils.hasText(secret)) {
            throw new IllegalStateException("mall.security.internal-relay-secret 未配置，拒绝发送未签名内部请求");
        }
        if (headers == null) return;
        final long timestamp = Instant.now().getEpochSecond();
        final String nonce = UUID.randomUUID().toString();
        final String bodyDigest = new InternalServiceRequestSigner(secret)
                .sha256((body == null ? "" : body).getBytes(StandardCharsets.UTF_8));
        final Map<String, String> identity = identity(headers);
        final String signedDigest = new InternalServiceRequestSigner(secret).sha256(
                (AuthHeaderRelaySignature.identityDigest(identity) + ":" + bodyDigest)
                        .getBytes(StandardCharsets.UTF_8));
        final String signature = new InternalServiceRequestSigner(secret).sign(
                SERVICE, PURPOSE, method, path, timestamp, nonce, signedDigest);
        headers.set(AuthHeaderNames.RELAY_SERVICE, SERVICE);
        headers.set(AuthHeaderNames.RELAY_TIMESTAMP, String.valueOf(timestamp));
        headers.set(AuthHeaderNames.RELAY_NONCE, nonce);
        headers.set(AuthHeaderNames.RELAY_SIGNATURE, signature);
        headers.set(AuthHeaderNames.RELAY_BODY_SHA256, bodyDigest);
        headers.set(AuthHeaderNames.RELAY_PURPOSE, PURPOSE);
    }

    /**
     * Signs the JSON representation used by RestClient's Jackson converter.
     * Keeping serialization here avoids callers hashing ad-hoc toString values.
     */
    public static void apply(final HttpHeaders headers, final String method, final String path,
            final Object body, final String secret) {
        if (body instanceof String) {
            apply(headers, method, path, (String) body, secret);
            return;
        }
        final String json;
        try {
            json = body == null ? "" : OBJECT_MAPPER.writeValueAsString(body);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("内部服务请求体序列化失败", exception);
        }
        apply(headers, method, path, json, secret);
    }

    private static Map<String, String> identity(final HttpHeaders headers) {
        final Map<String, String> values = new LinkedHashMap<>();
        for (final String name : java.util.List.of(AuthHeaderNames.ACCOUNT_ID, AuthHeaderNames.SUBJECT_TYPE,
                AuthHeaderNames.SUBJECT_ID, AuthHeaderNames.USERNAME, AuthHeaderNames.PORTAL_CODE,
                AuthHeaderNames.AUTHORITIES, AuthHeaderNames.ALL_PLATFORM, AuthHeaderNames.CITY_IDS,
                AuthHeaderNames.SUPPLIER_IDS, AuthHeaderNames.STATION_IDS, AuthHeaderNames.WAREHOUSE_IDS,
                AuthHeaderNames.DRIVER_IDS, AuthHeaderNames.LEADER_IDS)) {
            values.put(name, headers.getFirst(name));
        }
        return values;
    }
}
