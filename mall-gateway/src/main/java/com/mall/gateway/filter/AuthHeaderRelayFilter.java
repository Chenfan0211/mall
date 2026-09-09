package com.mall.gateway.filter;

import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.LoginTokenCodec;
import com.mall.common.security.LoginTokenDTO;
import com.mall.common.security.AuthHeaderRelaySignature;
import com.mall.common.security.InternalServiceRequestSigner;
import java.util.List;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Flux;

@Component
public class AuthHeaderRelayFilter implements GlobalFilter, Ordered {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final List<String> AUTH_HEADER_NAMES = List.of(
            AuthHeaderNames.ACCOUNT_ID,
            AuthHeaderNames.SUBJECT_TYPE,
            AuthHeaderNames.SUBJECT_ID,
            AuthHeaderNames.USERNAME,
            AuthHeaderNames.PORTAL_CODE,
            AuthHeaderNames.AUTHORITIES,
            AuthHeaderNames.ALL_PLATFORM,
            AuthHeaderNames.CITY_IDS,
            AuthHeaderNames.SUPPLIER_IDS,
            AuthHeaderNames.STATION_IDS,
            AuthHeaderNames.WAREHOUSE_IDS,
            AuthHeaderNames.DRIVER_IDS,
            AuthHeaderNames.LEADER_IDS,
            AuthHeaderNames.RELAY_SERVICE,
            AuthHeaderNames.RELAY_TIMESTAMP,
            AuthHeaderNames.RELAY_NONCE,
            AuthHeaderNames.RELAY_SIGNATURE,
            AuthHeaderNames.RELAY_BODY_SHA256,
            AuthHeaderNames.RELAY_PURPOSE);

    private final LoginTokenCodec loginTokenCodec;
    private final String relaySecret;

    public AuthHeaderRelayFilter(final LoginTokenCodec loginTokenCodec) {
        this(loginTokenCodec, configuredSecret());
    }

    @Autowired
    public AuthHeaderRelayFilter(final LoginTokenCodec loginTokenCodec,
            @org.springframework.beans.factory.annotation.Value("${mall.security.internal-relay-secret:}") final String relaySecret) {
        this.loginTokenCodec = loginTokenCodec;
        this.relaySecret = relaySecret == null ? "" : relaySecret;
    }

    @Override
    public Mono<Void> filter(final ServerWebExchange exchange, final GatewayFilterChain chain) {
        return DataBufferUtils.join(exchange.getRequest().getBody())
                .map(buffer -> {
                    final byte[] bytes = new byte[buffer.readableByteCount()];
                    buffer.read(bytes);
                    DataBufferUtils.release(buffer);
                    return bytes;
                })
                .defaultIfEmpty(new byte[0])
                .flatMap(body -> filterWithBody(exchange, chain, body));
    }

    private Mono<Void> filterWithBody(final ServerWebExchange exchange, final GatewayFilterChain chain,
            final byte[] body) {
        final String bearerToken = resolveBearerToken(exchange.getRequest());
        final LoginTokenDTO tokenDTO = loginTokenCodec.decode(bearerToken, "access");
        if (isProtectedApi(exchange.getRequest().getPath().value())
                && (tokenDTO == null || tokenDTO.getAccountId() == null)) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
        final String bodyDigest = new InternalServiceRequestSigner(relaySecret).sha256(body);
        final ServerHttpRequest request = new ServerHttpRequestDecorator(exchange.getRequest()) {
            @Override
            public reactor.core.publisher.Flux<DataBuffer> getBody() {
                return Flux.just(exchange.getResponse().bufferFactory().wrap(body));
            }
        }.mutate()
                .headers(headers -> {
                    AUTH_HEADER_NAMES.forEach(headers::remove);
                    if (tokenDTO == null || tokenDTO.getAccountId() == null) {
                        return;
                    }
                    headers.set(AuthHeaderNames.ACCOUNT_ID, String.valueOf(tokenDTO.getAccountId()));
                    headers.set(AuthHeaderNames.SUBJECT_TYPE, safeText(tokenDTO.getSubjectType() == null ? null : String.valueOf(tokenDTO.getSubjectType())));
                    headers.set(AuthHeaderNames.SUBJECT_ID, safeText(tokenDTO.getSubjectId() == null ? null : String.valueOf(tokenDTO.getSubjectId())));
                    headers.set(AuthHeaderNames.USERNAME, safeText(tokenDTO.getUsername()));
                    headers.set(AuthHeaderNames.PORTAL_CODE, safeText(tokenDTO.getPortalCode()));
                    headers.set(AuthHeaderNames.AUTHORITIES, join(tokenDTO.getAuthorities()));
                    headers.set(AuthHeaderNames.ALL_PLATFORM, String.valueOf(tokenDTO.isAllPlatform()));
                    headers.set(AuthHeaderNames.CITY_IDS, joinLongs(tokenDTO.getCityIds()));
                    headers.set(AuthHeaderNames.SUPPLIER_IDS, joinLongs(tokenDTO.getSupplierIds()));
                    headers.set(AuthHeaderNames.STATION_IDS, joinLongs(tokenDTO.getStationIds()));
                    headers.set(AuthHeaderNames.WAREHOUSE_IDS, joinLongs(tokenDTO.getWarehouseIds()));
                    headers.set(AuthHeaderNames.DRIVER_IDS, joinLongs(tokenDTO.getDriverIds()));
                    headers.set(AuthHeaderNames.LEADER_IDS, joinLongs(tokenDTO.getLeaderIds()));
                    if (!relaySecret.isBlank()) {
                        final String timestamp = String.valueOf(java.time.Instant.now().getEpochSecond());
                        final String nonce = java.util.UUID.randomUUID().toString();
                        final String signedDigest = new InternalServiceRequestSigner(relaySecret).sha256(
                                (AuthHeaderRelaySignature.identityDigest(identityHeaders(tokenDTO)) + ":" + bodyDigest)
                                        .getBytes(java.nio.charset.StandardCharsets.UTF_8));
                        final String signature = new InternalServiceRequestSigner(relaySecret).sign(
                                "mall-gateway", "gateway-auth-relay", exchange.getRequest().getMethod().name(),
                                exchange.getRequest().getPath().value(), Long.parseLong(timestamp), nonce,
                                signedDigest);
                        headers.set(AuthHeaderNames.RELAY_SERVICE, "mall-gateway");
                        headers.set(AuthHeaderNames.RELAY_TIMESTAMP, timestamp);
                        headers.set(AuthHeaderNames.RELAY_NONCE, nonce);
                        headers.set(AuthHeaderNames.RELAY_SIGNATURE, signature);
                        headers.set(AuthHeaderNames.RELAY_PURPOSE, "gateway-auth-relay");
                        headers.set(AuthHeaderNames.RELAY_BODY_SHA256, bodyDigest);
                    }
                })
                .build();
        return chain.filter(exchange.mutate().request(request).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }

    private String resolveBearerToken(final ServerHttpRequest request) {
        final String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(authorization) || !authorization.startsWith(BEARER_PREFIX)) {
            return null;
        }
        return authorization.substring(BEARER_PREFIX.length());
    }

    private boolean isProtectedApi(final String path) {
        if (path == null || !path.startsWith("/api/")) {
            return false;
        }
        if (isAnonymousAuthPath(path)) {
            return false;
        }
        // External payment providers cannot send the user's access token. These
        // endpoints still perform channel signature verification downstream.
        return !List.of(
                "/api/payment/wechat/transactions/notify",
                "/api/payment/wechat/refunds/notify",
                "/actuator/health",
                "/health").stream().anyMatch(path::equals);
    }

    private boolean isAnonymousAuthPath(final String path) {
        return List.of(
                "/api/auth/password-login",
                "/api/auth/refresh",
                "/api/auth/token/refresh",
                "/api/auth/wechat-login",
                "/api/auth/wechat-mini-program/login").contains(path);
    }

    private String safeText(final String value) {
        return value == null ? "" : value;
    }

    private String join(final List<String> values) {
        if (CollectionUtils.isEmpty(values)) {
            return "";
        }
        return String.join(",", values);
    }

    private String joinLongs(final List<Long> values) {
        if (CollectionUtils.isEmpty(values)) {
            return "";
        }
        return String.join(",", values.stream()
                .filter(value -> value != null)
                .map(String::valueOf)
                .toList());
    }

    private java.util.Map<String, String> identityHeaders(final LoginTokenDTO token) {
        final java.util.Map<String, String> values = new java.util.LinkedHashMap<>();
        values.put(AuthHeaderNames.ACCOUNT_ID, String.valueOf(token.getAccountId()));
        values.put(AuthHeaderNames.SUBJECT_TYPE, safeText(token.getSubjectType() == null ? null : String.valueOf(token.getSubjectType())));
        values.put(AuthHeaderNames.SUBJECT_ID, safeText(token.getSubjectId() == null ? null : String.valueOf(token.getSubjectId())));
        values.put(AuthHeaderNames.USERNAME, safeText(token.getUsername()));
        values.put(AuthHeaderNames.PORTAL_CODE, safeText(token.getPortalCode()));
        values.put(AuthHeaderNames.AUTHORITIES, join(token.getAuthorities()));
        values.put(AuthHeaderNames.ALL_PLATFORM, String.valueOf(token.isAllPlatform()));
        values.put(AuthHeaderNames.CITY_IDS, joinLongs(token.getCityIds()));
        values.put(AuthHeaderNames.SUPPLIER_IDS, joinLongs(token.getSupplierIds()));
        values.put(AuthHeaderNames.STATION_IDS, joinLongs(token.getStationIds()));
        values.put(AuthHeaderNames.WAREHOUSE_IDS, joinLongs(token.getWarehouseIds()));
        values.put(AuthHeaderNames.DRIVER_IDS, joinLongs(token.getDriverIds()));
        values.put(AuthHeaderNames.LEADER_IDS, joinLongs(token.getLeaderIds()));
        return values;
    }

    private static String configuredSecret() {
        final String property = System.getProperty("mall.security.internal-relay-secret");
        if (StringUtils.hasText(property)) return property;
        final String env = System.getenv("MALL_INTERNAL_RELAY_SECRET");
        return env == null ? "" : env;
    }
}
