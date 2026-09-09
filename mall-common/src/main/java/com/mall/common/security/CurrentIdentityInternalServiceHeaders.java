package com.mall.common.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpHeaders;

/** Signs a service command and the delegated end-user identity independently. */
public final class CurrentIdentityInternalServiceHeaders {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().findAndRegisterModules();

    private CurrentIdentityInternalServiceHeaders() { }

    public static void apply(final HttpHeaders headers, final String method, final String path, final Object body,
            final String relaySecret, final String callerService, final String purpose, final String callerSecret,
            final String delegatedAuthority) {
        CurrentIdentityRelayHeaders.apply(headers, method, path, body, relaySecret, delegatedAuthority);
        final String json;
        try {
            json = body == null ? "" : body instanceof String ? (String) body : OBJECT_MAPPER.writeValueAsString(body);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("内部服务请求体序列化失败", ex);
        }
        final InternalServiceRequestSigner signer = new InternalServiceRequestSigner(callerSecret);
        final long timestamp = Instant.now().toEpochMilli();
        final String nonce = UUID.randomUUID().toString();
        final String digest = signer.sha256(json.getBytes(StandardCharsets.UTF_8));
        headers.set(InternalServiceAuthHeaders.SERVICE, callerService);
        headers.set(InternalServiceAuthHeaders.PURPOSE, purpose);
        headers.set(InternalServiceAuthHeaders.TIMESTAMP, String.valueOf(timestamp));
        headers.set(InternalServiceAuthHeaders.NONCE, nonce);
        headers.set(InternalServiceAuthHeaders.SIGNATURE,
                signer.sign(callerService, purpose, method, path, timestamp, nonce, digest));
    }
}
