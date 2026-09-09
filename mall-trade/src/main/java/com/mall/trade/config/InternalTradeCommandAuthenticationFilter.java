package com.mall.trade.config;

import com.mall.api.trade.InternalTradeCommandPurpose;
import com.mall.common.security.DataScopeContext;
import com.mall.common.security.InternalDataPermissionContext;
import com.mall.common.security.InternalServiceAuthHeaders;
import com.mall.common.security.InternalServiceNonceReplayGuard;
import com.mall.common.security.InternalServiceRequestSigner;
import com.mall.common.security.MallLoginUser;
import com.mall.trade.mapper.OrdOrderItemMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.regex.Pattern;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

public final class InternalTradeCommandAuthenticationFilter extends OncePerRequestFilter {

    private static final String TRADE_MAPPER = OrdOrderItemMapper.class.getName() + '.';
    private static final List<Policy> POLICIES = List.of(
            new Policy("^/api/trade/order-items/[^/]+/aftersale-reservations/?$",
                    InternalTradeCommandPurpose.RESERVE, "mall-user",
                    "trade:order-item:aftersale-reserve", TRADE_MAPPER + "reserveAfterSaleQty"),
            new Policy("^/api/trade/order-items/[^/]+/aftersale-reservations/confirm/?$",
                    InternalTradeCommandPurpose.CONFIRM, "mall-operation-support",
                    "trade:order-item:aftersale-confirm", TRADE_MAPPER + "reserveAfterSaleQty"),
            new Policy("^/api/trade/order-items/[^/]+/aftersale-reservations/release/?$",
                    InternalTradeCommandPurpose.RELEASE, "mall-operation-support",
                    "trade:order-item:aftersale-release", TRADE_MAPPER + "releaseAfterSaleQty"),
            new Policy("^/api/trade/order-items/[^/]+/refund-success/?$",
                    InternalTradeCommandPurpose.REFUND_SUCCESS, "mall-operation-support",
                    "trade:order-item:refund-success", TRADE_MAPPER + "consumeReservedQty"));

    private final Map<String, InternalServiceRequestSigner> signers;
    private final InternalServiceNonceReplayGuard replayGuard;
    private final Clock clock;

    public InternalTradeCommandAuthenticationFilter(final Map<String, String> callerSecrets,
            final InternalServiceNonceReplayGuard replayGuard) {
        this(callerSecrets.entrySet().stream().collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey, entry -> new InternalServiceRequestSigner(entry.getValue()))),
                replayGuard, Clock.systemUTC());
    }

    InternalTradeCommandAuthenticationFilter(final Map<String, InternalServiceRequestSigner> signers,
            final InternalServiceNonceReplayGuard replayGuard, final Clock clock) {
        this.signers = signers;
        this.replayGuard = replayGuard;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(final HttpServletRequest request, final HttpServletResponse response,
            final FilterChain filterChain) throws ServletException, IOException {
        final Policy policy = policyFor(request);
        if (policy == null) {
            filterChain.doFilter(request, response);
            return;
        }
        final String service = request.getHeader(InternalServiceAuthHeaders.SERVICE);
        final String purpose = request.getHeader(InternalServiceAuthHeaders.PURPOSE);
        final String nonce = request.getHeader(InternalServiceAuthHeaders.NONCE);
        final long timestamp = parseTimestamp(request.getHeader(InternalServiceAuthHeaders.TIMESTAMP));
        final String signature = request.getHeader(InternalServiceAuthHeaders.SIGNATURE);
        if (!StringUtils.hasText(service)) {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, "内部服务签名无效");
            return;
        }
        if (!policy.service().equals(service)) {
            reject(response, HttpServletResponse.SC_FORBIDDEN, "内部服务主体无权执行该命令");
            return;
        }
        final InternalServiceRequestSigner signer = signers.get(policy.service());
        final CachedBodyRequest cachedRequest = new CachedBodyRequest(request);
        final String bodySha256 = signer == null ? null : signer.sha256(cachedRequest.body());
        if (!policy.purpose().equals(purpose) || signer == null
                || !signer.verify(signature, service, purpose, request.getMethod(), request.getRequestURI(),
                        timestamp, nonce, bodySha256)
                || !replayGuard.accept(service, nonce, timestamp, clock.millis())) {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, "内部服务签名无效");
            return;
        }
        try {
            authenticate(policy, service);
            filterChain.doFilter(cachedRequest, response);
        } finally {
            InternalDataPermissionContext.clear();
            DataScopeContext.clear();
            SecurityContextHolder.clearContext();
        }
    }

    private Policy policyFor(final HttpServletRequest request) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return null;
        }
        return POLICIES.stream()
                .filter(policy -> policy.path().matcher(request.getRequestURI()).matches())
                .findFirst().orElse(null);
    }

    private void authenticate(final Policy policy, final String service) {
        final UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                new MallLoginUser(0L, service, "internal"), null,
                Set.of(new SimpleGrantedAuthority(policy.authority())));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        final DataScopeContext.DataScope dataScope = new DataScopeContext.DataScope();
        dataScope.setAccountId(0L);
        DataScopeContext.set(dataScope);
        if (policy.mappedStatementId() != null) {
            InternalDataPermissionContext.allow(policy.mappedStatementId());
        }
    }

    private long parseTimestamp(final String value) {
        try {
            return Long.parseLong(value);
        } catch (final RuntimeException ex) {
            return Long.MIN_VALUE;
        }
    }

    private void reject(final HttpServletResponse response, final int status, final String message)
            throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.getWriter().write("{\"code\":\"" + status + "\",\"message\":\"" + message + "\"}");
    }

    private record Policy(Pattern path, String purpose, String service,
                          String authority, String mappedStatementId) {
        private Policy(final String path, final String purpose, final String service,
                final String authority, final String mappedStatementId) {
            this(Pattern.compile(path), purpose, service, authority, mappedStatementId);
        }
    }

    private static final class CachedBodyRequest extends HttpServletRequestWrapper {
        private final byte[] body;

        private CachedBodyRequest(final HttpServletRequest request) throws IOException {
            super(request);
            body = request.getInputStream().readAllBytes();
        }

        private byte[] body() {
            return body.clone();
        }

        @Override
        public ServletInputStream getInputStream() {
            final ByteArrayInputStream input = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public boolean isFinished() { return input.available() == 0; }
                @Override
                public boolean isReady() { return true; }
                @Override
                public void setReadListener(final ReadListener readListener) { }
                @Override
                public int read() { return input.read(); }
            };
        }

        @Override
        public BufferedReader getReader() {
            final Charset charset = getCharacterEncoding() == null
                    ? StandardCharsets.UTF_8 : Charset.forName(getCharacterEncoding());
            return new BufferedReader(new InputStreamReader(getInputStream(), charset));
        }
    }
}
