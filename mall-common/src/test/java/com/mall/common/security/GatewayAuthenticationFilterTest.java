package com.mall.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.ServletException;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.LinkedHashMap;

class GatewayAuthenticationFilterTest {

    private static final String SECRET = "relay-secret";
    private static final String URI = "/api/user/orders";

    private static LinkedHashMap<String, String> identity() {
        final LinkedHashMap<String, String> identity = new LinkedHashMap<>();
        identity.put(AuthHeaderNames.ACCOUNT_ID, "700001");
        identity.put(AuthHeaderNames.SUBJECT_TYPE, "");
        identity.put(AuthHeaderNames.SUBJECT_ID, "");
        identity.put(AuthHeaderNames.USERNAME, "");
        identity.put(AuthHeaderNames.PORTAL_CODE, "");
        identity.put(AuthHeaderNames.AUTHORITIES, "");
        identity.put(AuthHeaderNames.ALL_PLATFORM, "false");
        identity.put(AuthHeaderNames.CITY_IDS, "");
        identity.put(AuthHeaderNames.SUPPLIER_IDS, "");
        identity.put(AuthHeaderNames.STATION_IDS, "");
        identity.put(AuthHeaderNames.WAREHOUSE_IDS, "");
        identity.put(AuthHeaderNames.DRIVER_IDS, "");
        identity.put(AuthHeaderNames.LEADER_IDS, "");
        return identity;
    }

    private static MockHttpServletRequest buildRequest(final String nonce, final long timestamp, final String signature) {
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", URI);
        identity().forEach(request::addHeader);
        request.addHeader(AuthHeaderNames.RELAY_SERVICE, "mall-gateway");
        request.addHeader(AuthHeaderNames.RELAY_TIMESTAMP, String.valueOf(timestamp));
        request.addHeader(AuthHeaderNames.RELAY_NONCE, nonce);
        request.addHeader(AuthHeaderNames.RELAY_SIGNATURE, signature);
        request.addHeader(AuthHeaderNames.RELAY_PURPOSE, "gateway-auth-relay");
        return request;
    }

    private static MockHttpServletRequest signedRequest(final String nonce, final long timestamp) {
        return buildRequest(nonce, timestamp, new InternalServiceRequestSigner(SECRET).sign(
                "mall-gateway", "gateway-auth-relay", "GET", URI, timestamp, nonce,
                AuthHeaderRelaySignature.identityDigest(identity())));
    }

    @Test
    void doFilterInternal_withGatewayHeaders_setAuthenticationAndDataScope() throws ServletException, IOException {
        final GatewayAuthenticationFilter filter = new GatewayAuthenticationFilter();
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AuthHeaderNames.ACCOUNT_ID, "700001");
        request.addHeader(AuthHeaderNames.USERNAME, "test_platform_admin");
        request.addHeader(AuthHeaderNames.PORTAL_CODE, "admin");
        request.addHeader(AuthHeaderNames.AUTHORITIES, "operation:todo:view,operation:exception:view");
        request.addHeader(AuthHeaderNames.ALL_PLATFORM, "true");
        request.addHeader(AuthHeaderNames.CITY_IDS, "440100,440300");
        final MockHttpServletResponse response = new MockHttpServletResponse();
        final FilterChain filterChain = (final ServletRequest servletRequest, final ServletResponse servletResponse) -> {
            final MallLoginUser loginUser =
                    (MallLoginUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            assertEquals(700001L, loginUser.getAccountId());
            assertEquals("admin", loginUser.getPortalCode());
            assertTrue(SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                    .anyMatch(authority -> "operation:todo:view".equals(authority.getAuthority())));
            assertTrue(DataScopeContext.get().isAllPlatform());
            assertTrue(DataScopeContext.get().getCityIds().contains(440100L));
        };

        filter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNull(DataScopeContext.get());
    }

    @Test
    void doFilterInternal_productionRejectsUnsignedIdentityHeaders() throws ServletException, IOException {
        final GatewayAuthenticationFilter filter = new GatewayAuthenticationFilter(SECRET, true);
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AuthHeaderNames.ACCOUNT_ID, "700001");
        final MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> { throw new AssertionError("unsigned request forwarded"); });
        assertEquals(401, response.getStatus());
    }

    @Test
    void doFilterInternal_productionAcceptsSignedIdentityHeaders() throws ServletException, IOException {
        final GatewayAuthenticationFilter filter = new GatewayAuthenticationFilter(SECRET, true);
        final MockHttpServletRequest request = signedRequest("nonce-accept", java.time.Instant.now().getEpochSecond());
        final MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> {
            assertEquals(700001L, CurrentUser.requireId());
        });
        assertEquals(200, response.getStatus());
    }

    @Test
    void doFilterInternal_rejectsTamperedRelaySignature() throws ServletException, IOException {
        final GatewayAuthenticationFilter filter = new GatewayAuthenticationFilter(SECRET, true);
        final long timestamp = java.time.Instant.now().getEpochSecond();
        final String valid = new InternalServiceRequestSigner(SECRET).sign(
                "mall-gateway", "gateway-auth-relay", "GET", URI, timestamp, "nonce-tamper",
                AuthHeaderRelaySignature.identityDigest(identity()));
        final char first = valid.charAt(0);
        final String tampered = ((first == 'A') ? 'B' : 'A') + valid.substring(1);
        final MockHttpServletRequest request = buildRequest("nonce-tamper", timestamp, tampered);
        final MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> { throw new AssertionError("tampered signature forwarded"); });
        assertEquals(401, response.getStatus());
    }

    @Test
    void doFilterInternal_rejectsExpiredRelayTimestamp() throws ServletException, IOException {
        final GatewayAuthenticationFilter filter = new GatewayAuthenticationFilter(SECRET, true);
        final long expired = java.time.Instant.now().getEpochSecond() - 1000L;
        final MockHttpServletRequest request = signedRequest("nonce-expired", expired);
        final MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> { throw new AssertionError("expired timestamp forwarded"); });
        assertEquals(401, response.getStatus());
    }

    @Test
    void doFilterInternal_rejectsReplayedNonce() throws ServletException, IOException {
        final GatewayAuthenticationFilter filter = new GatewayAuthenticationFilter(SECRET, true);
        final MockHttpServletRequest first = signedRequest("nonce-replay", java.time.Instant.now().getEpochSecond());
        final MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        filter.doFilter(first, firstResponse, (req, res) -> { });
        assertEquals(200, firstResponse.getStatus());

        final MockHttpServletResponse replayResponse = new MockHttpServletResponse();
        filter.doFilter(first, replayResponse, (req, res) -> { throw new AssertionError("replayed nonce forwarded"); });
        assertEquals(401, replayResponse.getStatus());
    }

    @Test
    void doFilterInternal_rejectsBodyDigestTampering() throws ServletException, IOException {
        final GatewayAuthenticationFilter filter = new GatewayAuthenticationFilter(SECRET, true);
        final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/trade/orders");
        request.setContent("{\"amount\":2}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        request.addHeader(AuthHeaderNames.ACCOUNT_ID, "700001");
        request.addHeader(AuthHeaderNames.RELAY_SERVICE, "mall-gateway");
        request.addHeader(AuthHeaderNames.RELAY_PURPOSE, "gateway-auth-relay");
        final long timestamp = java.time.Instant.now().getEpochSecond();
        final String nonce = "nonce-body";
        request.addHeader(AuthHeaderNames.RELAY_TIMESTAMP, String.valueOf(timestamp));
        request.addHeader(AuthHeaderNames.RELAY_NONCE, nonce);
        request.addHeader(AuthHeaderNames.RELAY_BODY_SHA256, "00");
        final LinkedHashMap<String, String> identity = new LinkedHashMap<>();
        identity.put(AuthHeaderNames.ACCOUNT_ID, "700001");
        identity.put(AuthHeaderNames.SUBJECT_TYPE, null);
        identity.put(AuthHeaderNames.SUBJECT_ID, null);
        identity.put(AuthHeaderNames.USERNAME, null);
        identity.put(AuthHeaderNames.PORTAL_CODE, null);
        identity.put(AuthHeaderNames.AUTHORITIES, null);
        identity.put(AuthHeaderNames.ALL_PLATFORM, null);
        identity.put(AuthHeaderNames.CITY_IDS, null);
        identity.put(AuthHeaderNames.SUPPLIER_IDS, null);
        identity.put(AuthHeaderNames.STATION_IDS, null);
        identity.put(AuthHeaderNames.WAREHOUSE_IDS, null);
        identity.put(AuthHeaderNames.DRIVER_IDS, null);
        identity.put(AuthHeaderNames.LEADER_IDS, null);
        final String digest = AuthHeaderRelaySignature.identityDigest(identity);
        request.addHeader(AuthHeaderNames.RELAY_SIGNATURE, new InternalServiceRequestSigner(SECRET).sign(
                "mall-gateway", "gateway-auth-relay", "POST", "/api/trade/orders", timestamp, nonce,
                new InternalServiceRequestSigner(SECRET).sha256((digest + ":00").getBytes(java.nio.charset.StandardCharsets.UTF_8))));
        final MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> {
            throw new AssertionError("tampered body forwarded");
        });
        assertEquals(401, response.getStatus());
    }

    @Test
    void doFilterInternal_productionRejectsWhenRedisNonceStoreWasNotInstalled() throws Exception {
        final String previous = System.getProperty("spring.profiles.active");
        try {
            System.setProperty("spring.profiles.active", "prod");
            final GatewayAuthenticationFilter filter = new GatewayAuthenticationFilter(SECRET, true);
            final MockHttpServletRequest request = new MockHttpServletRequest("GET", URI);
            request.addHeader(AuthHeaderNames.ACCOUNT_ID, "700001");
            final MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request, response, (req, res) -> {
                throw new AssertionError("production must fail closed without Redis nonce store");
            });
            assertEquals(401, response.getStatus());
        } finally {
            if (previous == null) {
                System.clearProperty("spring.profiles.active");
            } else {
                System.setProperty("spring.profiles.active", previous);
            }
        }
    }

    @Test
    void doFilterInternal_sandboxRejectsUnsignedIdentityHeadersByDefault() throws Exception {
        final String previousProfile = System.getProperty("spring.profiles.active");
        final String previousRequired = System.getProperty("mall.security.internal-relay-require-signature");
        try {
            System.setProperty("spring.profiles.active", "sandbox");
            System.clearProperty("mall.security.internal-relay-require-signature");
            final GatewayAuthenticationFilter filter = new GatewayAuthenticationFilter();
            final MockHttpServletRequest request = new MockHttpServletRequest("GET", URI);
            request.addHeader(AuthHeaderNames.ACCOUNT_ID, "700001");
            final MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request, response, (req, res) -> {
                throw new AssertionError("sandbox must fail closed for unsigned identity headers");
            });

            assertEquals(401, response.getStatus());
        } finally {
            restoreProperty("spring.profiles.active", previousProfile);
            restoreProperty("mall.security.internal-relay-require-signature", previousRequired);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"prod", "sandbox"})
    void doFilterInternal_springProtectedProfileRejectsUnsignedIdentityHeadersWithoutJvmProperties(
            final String profile) throws Exception {
        final String previousProfile = System.getProperty("spring.profiles.active");
        final String previousRequired = System.getProperty("mall.security.internal-relay-require-signature");
        try {
            System.clearProperty("spring.profiles.active");
            System.clearProperty("mall.security.internal-relay-require-signature");
            final MockEnvironment environment = new MockEnvironment();
            environment.setActiveProfiles(profile);
            environment.setProperty("mall.security.internal-relay-secret", SECRET);
            final GatewayAuthenticationFilter filter = new GatewayAuthenticationFilter(environment);
            final MockHttpServletRequest request = new MockHttpServletRequest("GET", URI);
            request.addHeader(AuthHeaderNames.ACCOUNT_ID, "700001");
            final MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request, response, (req, res) -> {
                throw new AssertionError("Spring protected profile must reject unsigned identity headers");
            });

            assertEquals(401, response.getStatus());
        } finally {
            restoreProperty("spring.profiles.active", previousProfile);
            restoreProperty("mall.security.internal-relay-require-signature", previousRequired);
        }
    }

    private void restoreProperty(final String name, final String value) {
        if (value == null) {
            System.clearProperty(name);
        } else {
            System.setProperty(name, value);
        }
    }
}
