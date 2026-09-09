package com.mall.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

public class GatewayAuthenticationFilter extends OncePerRequestFilter {
    private static volatile InternalServiceNonceStore nonceStore = new InMemoryNonceStore();

    private final String relaySecret;
    private final boolean relayRequired;
    private final boolean protectedProfile;

    public GatewayAuthenticationFilter() {
        this(configuredSecret(), configuredRequired(), protectedProfile());
    }

    public GatewayAuthenticationFilter(final String relaySecret, final boolean relayRequired) {
        this(relaySecret, relayRequired, protectedProfile());
    }

    /**
     * Builds a filter from the owning Spring application context. Security chains
     * must use this constructor so --spring.profiles.active is not lost when the
     * filter is manually inserted into HttpSecurity.
     */
    public GatewayAuthenticationFilter(final Environment environment) {
        this(environment.getProperty("mall.security.internal-relay-secret", ""),
                environment.getProperty("mall.security.internal-relay-require-signature", Boolean.class, false)
                        || protectedProfile(environment),
                protectedProfile(environment));
    }

    private GatewayAuthenticationFilter(final String relaySecret, final boolean relayRequired,
            final boolean protectedProfile) {
        this.relaySecret = relaySecret == null ? "" : relaySecret;
        this.relayRequired = relayRequired;
        this.protectedProfile = protectedProfile;
    }

    /** Configured by the application context; production uses Redis, tests may use memory. */
    public static void configureNonceStore(final InternalServiceNonceStore store) {
        if (store != null) {
            nonceStore = store;
        }
    }

    @Override
    protected void doFilterInternal(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final FilterChain filterChain) throws ServletException, IOException {
        try {
            final byte[] body = request.getInputStream().readAllBytes();
            final HttpServletRequest effectiveRequest = body.length == 0
                    ? request : new CachedBodyRequest(request, body);
            if (!verifyRelay(effectiveRequest, body)) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "身份转发签名无效");
                return;
            }
            setAuthentication(effectiveRequest);
            filterChain.doFilter(effectiveRequest, response);
        } finally {
            DataScopeContext.clear();
            SecurityContextHolder.clearContext();
        }
    }

    private boolean verifyRelay(final HttpServletRequest request, final byte[] body) {
        final boolean hasIdentity = StringUtils.hasText(request.getHeader(AuthHeaderNames.ACCOUNT_ID));
        if (!hasIdentity || !relayRequired) return true;
        // Production must never fall back to the process-local nonce store. If the
        // Redis-backed store was not installed during startup, fail closed rather
        // than accepting replayable relay requests.
        if (protectedProfile && nonceStore instanceof InMemoryNonceStore) return false;
        if (!StringUtils.hasText(relaySecret)) return false;
        try {
            final long timestamp = Long.parseLong(request.getHeader(AuthHeaderNames.RELAY_TIMESTAMP));
            final String nonce = request.getHeader(AuthHeaderNames.RELAY_NONCE);
            final String service = request.getHeader(AuthHeaderNames.RELAY_SERVICE);
            final java.util.Map<String, String> identity = new java.util.LinkedHashMap<>();
            for (final String name : java.util.List.of(AuthHeaderNames.ACCOUNT_ID, AuthHeaderNames.SUBJECT_TYPE,
                    AuthHeaderNames.SUBJECT_ID, AuthHeaderNames.USERNAME, AuthHeaderNames.PORTAL_CODE,
                    AuthHeaderNames.AUTHORITIES, AuthHeaderNames.ALL_PLATFORM, AuthHeaderNames.CITY_IDS,
                    AuthHeaderNames.SUPPLIER_IDS, AuthHeaderNames.STATION_IDS, AuthHeaderNames.WAREHOUSE_IDS,
                    AuthHeaderNames.DRIVER_IDS, AuthHeaderNames.LEADER_IDS)) {
                identity.put(name, request.getHeader(name));
            }
            final String digest = AuthHeaderRelaySignature.identityDigest(identity);
            final String bodyDigest = request.getHeader(AuthHeaderNames.RELAY_BODY_SHA256);
            if (body.length > 0 && !StringUtils.hasText(bodyDigest)) return false;
            if (StringUtils.hasText(bodyDigest)) {
                final String actualBodyDigest = new InternalServiceRequestSigner(relaySecret).sha256(body);
                if (!actualBodyDigest.equalsIgnoreCase(bodyDigest)) return false;
            }
            final String signedDigest = bodyDigest == null ? digest
                    : new InternalServiceRequestSigner(relaySecret).sha256(
                            (digest + ":" + bodyDigest).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            final boolean signatureValid = "mall-gateway".equals(service)
                    && "gateway-auth-relay".equals(request.getHeader(AuthHeaderNames.RELAY_PURPOSE))
                    && new InternalServiceRequestSigner(relaySecret).verify(
                            request.getHeader(AuthHeaderNames.RELAY_SIGNATURE), service,
                            "gateway-auth-relay", request.getMethod(), request.getRequestURI().split("\\?", 2)[0], timestamp, nonce, signedDigest)
                    && Math.abs(java.time.Instant.now().getEpochSecond() - timestamp) <= 300;
            if (!signatureValid || !StringUtils.hasText(nonce)) return false;
            return nonceStore.claim(service + ':' + nonce, java.time.Duration.ofMinutes(5));
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private static String configuredSecret() {
        final String property = System.getProperty("mall.security.internal-relay-secret");
        if (StringUtils.hasText(property)) return property;
        final String env = System.getenv("MALL_INTERNAL_RELAY_SECRET");
        return env == null ? "" : env;
    }

    private static boolean configuredRequired() {
        final String explicit = System.getProperty("mall.security.internal-relay-require-signature",
                System.getenv("MALL_INTERNAL_RELAY_REQUIRE_SIGNATURE"));
        final String profiles = System.getProperty("spring.profiles.active",
                System.getenv().getOrDefault("SPRING_PROFILES_ACTIVE", ""));
        return Boolean.parseBoolean(explicit) || java.util.Arrays.stream(profiles.split(","))
                .map(String::trim)
                .anyMatch(profile -> "prod".equals(profile) || "sandbox".equals(profile));
    }

    private static boolean protectedProfile() {
        final String profiles = System.getProperty("spring.profiles.active",
                System.getenv().getOrDefault("SPRING_PROFILES_ACTIVE", ""));
        return java.util.Arrays.stream(profiles.split(","))
                .map(String::trim)
                .anyMatch(profile -> "prod".equals(profile) || "sandbox".equals(profile));
    }

    private static boolean protectedProfile(final Environment environment) {
        return environment != null && environment.acceptsProfiles(Profiles.of("prod", "sandbox"));
    }

    private void setAuthentication(final HttpServletRequest request) {
        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            return;
        }
        final Long accountId = parseLong(request.getHeader(AuthHeaderNames.ACCOUNT_ID));
        if (accountId == null) {
            return;
        }
        final String username = request.getHeader(AuthHeaderNames.USERNAME);
        final String portalCode = request.getHeader(AuthHeaderNames.PORTAL_CODE);
        final MallLoginUser loginUser = new MallLoginUser(accountId, username, portalCode,
                parseLong(request.getHeader(AuthHeaderNames.SUBJECT_TYPE)),
                parseLong(request.getHeader(AuthHeaderNames.SUBJECT_ID)));
        final Set<SimpleGrantedAuthority> authorities = split(request.getHeader(AuthHeaderNames.AUTHORITIES)).stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toSet());
        final UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(loginUser, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        DataScopeContext.set(buildDataScope(request, accountId));
    }

    private DataScopeContext.DataScope buildDataScope(final HttpServletRequest request, final Long accountId) {
        final DataScopeContext.DataScope dataScope = new DataScopeContext.DataScope();
        dataScope.setAccountId(accountId);
        dataScope.setAllPlatform(Boolean.parseBoolean(request.getHeader(AuthHeaderNames.ALL_PLATFORM)));
        dataScope.setCityIds(parseLongSet(request.getHeader(AuthHeaderNames.CITY_IDS)));
        dataScope.setSupplierIds(parseLongSet(request.getHeader(AuthHeaderNames.SUPPLIER_IDS)));
        dataScope.setStationIds(parseLongSet(request.getHeader(AuthHeaderNames.STATION_IDS)));
        dataScope.setWarehouseIds(parseLongSet(request.getHeader(AuthHeaderNames.WAREHOUSE_IDS)));
        dataScope.setDriverIds(parseLongSet(request.getHeader(AuthHeaderNames.DRIVER_IDS)));
        dataScope.setLeaderIds(parseLongSet(request.getHeader(AuthHeaderNames.LEADER_IDS)));
        return dataScope;
    }

    private Set<Long> parseLongSet(final String value) {
        return split(value).stream()
                .map(this::parseLong)
                .filter(item -> item != null)
                .collect(Collectors.toSet());
    }

    private Long parseLong(final String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private Set<String> split(final String value) {
        if (!StringUtils.hasText(value)) {
            return Collections.emptySet();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
    }

    private static final class InMemoryNonceStore implements InternalServiceNonceStore {
        private final java.util.concurrent.ConcurrentHashMap<String, Long> claimed = new java.util.concurrent.ConcurrentHashMap<>();
        @Override public boolean claim(final String key, final java.time.Duration ttl) {
            final long now = System.currentTimeMillis();
            claimed.entrySet().removeIf(entry -> entry.getValue() <= now);
            return claimed.putIfAbsent(key, now + ttl.toMillis()) == null;
        }
    }

    private static final class CachedBodyRequest extends jakarta.servlet.http.HttpServletRequestWrapper {
        private final byte[] body;
        CachedBodyRequest(final HttpServletRequest request, final byte[] body) { super(request); this.body = body; }
        @Override public jakarta.servlet.ServletInputStream getInputStream() {
            final java.io.ByteArrayInputStream input = new java.io.ByteArrayInputStream(body);
            return new jakarta.servlet.ServletInputStream() {
                @Override public int read() { return input.read(); }
                @Override public boolean isFinished() { return input.available() == 0; }
                @Override public boolean isReady() { return true; }
                @Override public void setReadListener(final jakarta.servlet.ReadListener listener) { }
            };
        }
        @Override public java.io.BufferedReader getReader() {
            return new java.io.BufferedReader(new java.io.InputStreamReader(getInputStream(), java.nio.charset.StandardCharsets.UTF_8));
        }
    }
}
