package com.mall.common.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StringUtils;

/** Adds caller-specific HMAC headers to a service-to-service command. */
public final class InternalServiceRequestHeaders {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().findAndRegisterModules();

    private InternalServiceRequestHeaders() {
    }

    public static void apply(final HttpHeaders headers, final String service, final String purpose,
            final String method, final String path, final Object body, final String secret) {
        // Unit-test clients may omit the caller secret; protected target filters
        // still fail closed when the signature is absent. Production preflight
        // must provide the secret for the command to be accepted.
        if (!StringUtils.hasText(secret)) {
            return;
        }
        final String json;
        try {
            json = body == null ? "" : body instanceof String
                    ? (String) body : OBJECT_MAPPER.writeValueAsString(body);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("内部服务请求体序列化失败", exception);
        }
        final String nonce = UUID.randomUUID().toString();
        final long timestamp = Instant.now().getEpochSecond();
        final InternalServiceRequestSigner signer = new InternalServiceRequestSigner(secret);
        final String digest = signer.sha256(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        headers.set(InternalServiceAuthHeaders.SERVICE, service);
        headers.set(InternalServiceAuthHeaders.PURPOSE, purpose);
        headers.set(InternalServiceAuthHeaders.TIMESTAMP, String.valueOf(timestamp));
        headers.set(InternalServiceAuthHeaders.NONCE, nonce);
        headers.set(InternalServiceAuthHeaders.SIGNATURE,
                signer.sign(service, purpose, method, path, timestamp, nonce, digest));
    }
}
