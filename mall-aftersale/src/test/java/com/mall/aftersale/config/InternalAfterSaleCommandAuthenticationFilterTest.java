package com.mall.aftersale.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.aftersale.InternalAfterSaleCommandPurpose;
import com.mall.common.security.InternalServiceAuthHeaders;
import com.mall.common.security.InternalServiceNonceReplayGuard;
import com.mall.common.security.InternalServiceRequestSigner;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

class InternalAfterSaleCommandAuthenticationFilterTest {

    private static final String SECRET = "receipt-test-internal-secret-32-bytes";
    private static final long TIMESTAMP = 1788062400000L;
    private static final String PATH = "/api/aftersale/after-sales/767092/reservation-receipt";
    private static final String BODY = "{\"confirmed\":true,\"idempotentKey\":\"confirm:767092\","
            + "\"orderItemId\":767101}";

    private MockMvc mockMvc;
    private InternalServiceRequestSigner signer;

    @BeforeEach
    void setUp() {
        final Set<String> nonces = ConcurrentHashMap.newKeySet();
        final InternalServiceNonceReplayGuard replayGuard = new InternalServiceNonceReplayGuard(
                Duration.ofMinutes(5), (key, ttl) -> nonces.add(key));
        final Clock clock = Clock.fixed(Instant.ofEpochMilli(TIMESTAMP), ZoneOffset.UTC);
        signer = new InternalServiceRequestSigner(SECRET);
        mockMvc = MockMvcBuilders.standaloneSetup(new ReceiptEndpoint())
                .addFilters(new InternalAfterSaleCommandAuthenticationFilter(SECRET, replayGuard, clock))
                .build();
    }

    @Test
    void signedReceipt_isAcceptedOnlyOnce() throws Exception {
        mockMvc.perform(signed(BODY, "nonce-once")).andExpect(status().isOk());
        mockMvc.perform(signed(BODY, "nonce-once")).andExpect(status().isUnauthorized());
    }

    @Test
    void bodyChangedAfterSigning_isRejected() throws Exception {
        final String tampered = BODY.replace("true", "false");
        mockMvc.perform(signed(tampered, "nonce-body", BODY)).andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder signed(
            final String body, final String nonce) {
        return signed(body, nonce, body);
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder signed(
            final String body, final String nonce, final String signedBody) {
        final String bodySha256 = signer.sha256(signedBody.getBytes(StandardCharsets.UTF_8));
        final String signature = signer.sign("mall-operation-support",
                InternalAfterSaleCommandPurpose.RESERVATION_RECEIPT, "POST", PATH, TIMESTAMP,
                nonce, bodySha256);
        return post(PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .header(InternalServiceAuthHeaders.SERVICE, "mall-operation-support")
                .header(InternalServiceAuthHeaders.PURPOSE,
                        InternalAfterSaleCommandPurpose.RESERVATION_RECEIPT)
                .header(InternalServiceAuthHeaders.TIMESTAMP, String.valueOf(TIMESTAMP))
                .header(InternalServiceAuthHeaders.NONCE, nonce)
                .header(InternalServiceAuthHeaders.SIGNATURE, signature);
    }

    @RestController
    private static final class ReceiptEndpoint {
        @PostMapping(PATH)
        String receipt() {
            return "ok";
        }
    }
}
