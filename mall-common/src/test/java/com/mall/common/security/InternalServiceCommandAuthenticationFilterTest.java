package com.mall.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class InternalServiceCommandAuthenticationFilterTest {

    private static final String SECRET = "station-command-secret-at-least-32-bytes";
    private static final String PATH = "/internal/finance/withdraws";
    private static final long NOW = 1_788_050_000_000L;

    @Test
    void protectedCommand_requiresExpectedCallerPurposeAndFreshNonce() throws Exception {
        final AtomicBoolean claimed = new AtomicBoolean();
        final InternalServiceCommandAuthenticationFilter filter = filter((key, ttl) -> claimed.compareAndSet(false, true));

        final MockHttpServletResponse missing = execute(filter, request(null, "{}"));
        assertEquals(401, missing.getStatus());

        final MockHttpServletRequest validRequest = request("nonce-1", "{}");
        assertEquals(200, execute(filter, validRequest).getStatus());
        assertEquals(401, execute(filter, request("nonce-1", "{}")).getStatus());
    }

    @Test
    void protectedCommand_rejectsTamperedBody() throws Exception {
        final InternalServiceCommandAuthenticationFilter filter = filter((key, ttl) -> true);
        final MockHttpServletRequest request = request("nonce-2", "{\"amount\":1}");
        request.setContent("{\"amount\":2}".getBytes(StandardCharsets.UTF_8));

        assertEquals(401, execute(filter, request).getStatus());
    }

    @Test
    void unrelatedPath_isNotIntercepted() throws Exception {
        final InternalServiceCommandAuthenticationFilter filter = filter((key, ttl) -> false);
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/finance/withdraws");
        final MockFilterChain chain = new MockFilterChain();
        final MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, chain);

        assertTrue(chain.getRequest() != null);
        assertFalse(response.isCommitted());
    }

    @Test
    void samePath_selectsPolicyByCallerInsteadOfFirstConfiguredPolicy() throws Exception {
        final String jobSecret = "job-command-secret-at-least-32-bytes";
        final InternalServiceCommandAuthenticationFilter filter = new InternalServiceCommandAuthenticationFilter(
                List.of(
                        new InternalServiceCommandAuthenticationFilter.Policy(
                                "POST", "^/internal/finance/withdraws$", "mall-station", "finance.withdraw.apply"),
                        new InternalServiceCommandAuthenticationFilter.Policy(
                                "POST", "^/internal/finance/withdraws$", "mall-job", "finance.withdraw.recover")),
                Map.of("mall-station", SECRET, "mall-job", jobSecret),
                new InternalServiceNonceReplayGuard(java.time.Duration.ofMinutes(5), (key, ttl) -> true),
                Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC));
        final MockHttpServletRequest request = signedRequest(
                "mall-job", "finance.withdraw.recover", jobSecret, "job-nonce", "{}");

        assertEquals(200, execute(filter, request).getStatus());
    }

    @Test
    void protectedPath_rejectsCallerWithoutMatchingPolicy() throws Exception {
        final InternalServiceCommandAuthenticationFilter filter = filter((key, ttl) -> true);
        final MockHttpServletRequest request = signedRequest(
                "mall-job", "finance.withdraw.apply", SECRET, "wrong-caller", "{}");

        assertEquals(401, execute(filter, request).getStatus());
    }

    private InternalServiceCommandAuthenticationFilter filter(final InternalServiceNonceStore store) {
        return new InternalServiceCommandAuthenticationFilter(
                List.of(new InternalServiceCommandAuthenticationFilter.Policy(
                        "POST", "^/internal/finance/withdraws$", "mall-station", "finance.withdraw.apply")),
                Map.of("mall-station", SECRET), new InternalServiceNonceReplayGuard(java.time.Duration.ofMinutes(5), store),
                Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC));
    }

    private MockHttpServletRequest request(final String nonce, final String signedBody) {
        final MockHttpServletRequest request = new MockHttpServletRequest("POST", PATH);
        request.setContentType("application/json");
        request.setContent(signedBody.getBytes(StandardCharsets.UTF_8));
        if (nonce == null) return request;
        final InternalServiceRequestSigner signer = new InternalServiceRequestSigner(SECRET);
        final String digest = signer.sha256(signedBody.getBytes(StandardCharsets.UTF_8));
        request.addHeader(InternalServiceAuthHeaders.SERVICE, "mall-station");
        request.addHeader(InternalServiceAuthHeaders.PURPOSE, "finance.withdraw.apply");
        request.addHeader(InternalServiceAuthHeaders.TIMESTAMP, String.valueOf(NOW));
        request.addHeader(InternalServiceAuthHeaders.NONCE, nonce);
        request.addHeader(InternalServiceAuthHeaders.SIGNATURE,
                signer.sign("mall-station", "finance.withdraw.apply", "POST", PATH, NOW, nonce, digest));
        return request;
    }

    private MockHttpServletRequest signedRequest(final String service, final String purpose,
            final String secret, final String nonce, final String body) {
        final MockHttpServletRequest request = new MockHttpServletRequest("POST", PATH);
        request.setContentType("application/json");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        final InternalServiceRequestSigner signer = new InternalServiceRequestSigner(secret);
        final String digest = signer.sha256(body.getBytes(StandardCharsets.UTF_8));
        request.addHeader(InternalServiceAuthHeaders.SERVICE, service);
        request.addHeader(InternalServiceAuthHeaders.PURPOSE, purpose);
        request.addHeader(InternalServiceAuthHeaders.TIMESTAMP, String.valueOf(NOW));
        request.addHeader(InternalServiceAuthHeaders.NONCE, nonce);
        request.addHeader(InternalServiceAuthHeaders.SIGNATURE,
                signer.sign(service, purpose, "POST", PATH, NOW, nonce, digest));
        return request;
    }

    private MockHttpServletResponse execute(final InternalServiceCommandAuthenticationFilter filter,
            final MockHttpServletRequest request) throws Exception {
        final MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
