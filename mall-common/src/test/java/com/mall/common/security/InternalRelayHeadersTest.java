package com.mall.common.security;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.LinkedHashMap;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class InternalRelayHeadersTest {

    @Test
    void applyRejectsBlankSecretInsteadOfSendingUnsignedRequest() {
        assertThrows(IllegalStateException.class, () -> InternalRelayHeaders.apply(
                new HttpHeaders(), "POST", "/internal", "{}", "  "));
    }

    @Test
    void applyObjectBodyProducesVerifiableRelaySignature() {
        final HttpHeaders headers = new HttpHeaders();
        headers.set(AuthHeaderNames.ACCOUNT_ID, "42");
        headers.set(AuthHeaderNames.USERNAME, "mall-payment");
        headers.set(AuthHeaderNames.AUTHORITIES, "trade:order:mark-paid");
        final String secret = "relay-test-secret";
        InternalRelayHeaders.apply(headers, "POST", "/api/trade/orders/O-1/mark-paid",
                Map.of("payNo", "P-1", "idempotentKey", "K-1"), secret);

        final InternalServiceRequestSigner signer = new InternalServiceRequestSigner(secret);
        final Map<String, String> identity = new LinkedHashMap<>();
        identity.put(AuthHeaderNames.ACCOUNT_ID, "42");
        identity.put(AuthHeaderNames.USERNAME, "mall-payment");
        identity.put(AuthHeaderNames.AUTHORITIES, "trade:order:mark-paid");
        for (final String name : java.util.List.of(AuthHeaderNames.SUBJECT_TYPE, AuthHeaderNames.SUBJECT_ID,
                AuthHeaderNames.PORTAL_CODE, AuthHeaderNames.ALL_PLATFORM, AuthHeaderNames.CITY_IDS,
                AuthHeaderNames.SUPPLIER_IDS, AuthHeaderNames.STATION_IDS, AuthHeaderNames.WAREHOUSE_IDS,
                AuthHeaderNames.DRIVER_IDS, AuthHeaderNames.LEADER_IDS)) {
            identity.put(name, null);
        }
        final String identityDigest = AuthHeaderRelaySignature.identityDigest(identity);
        final String signedDigest = signer.sha256((identityDigest + ":"
                + headers.getFirst(AuthHeaderNames.RELAY_BODY_SHA256)).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertTrue(signer.verify(headers.getFirst(AuthHeaderNames.RELAY_SIGNATURE),
                "mall-gateway", "gateway-auth-relay", "POST", "/api/trade/orders/O-1/mark-paid",
                Long.parseLong(headers.getFirst(AuthHeaderNames.RELAY_TIMESTAMP)),
                headers.getFirst(AuthHeaderNames.RELAY_NONCE), signedDigest));
    }
}
