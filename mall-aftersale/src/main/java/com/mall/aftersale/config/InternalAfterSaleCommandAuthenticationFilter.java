package com.mall.aftersale.config;

import com.mall.api.aftersale.InternalAfterSaleCommandPurpose;
import com.mall.common.security.DataScopeContext;
import com.mall.common.security.InternalServiceAuthHeaders;
import com.mall.common.security.InternalServiceNonceReplayGuard;
import com.mall.common.security.InternalServiceRequestSigner;
import com.mall.common.security.MallLoginUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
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
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

public final class InternalAfterSaleCommandAuthenticationFilter extends OncePerRequestFilter {

    private static final String SERVICE_NAME = "mall-operation-support";
    private static final String AUTHORITY = "aftersale:reservation-receipt:record";
    private static final Pattern RECEIPT_PATH = Pattern.compile(
            "^/api/aftersale/after-sales/[^/]+/reservation-receipt/?$");

    private final InternalServiceRequestSigner signer;
    private final InternalServiceNonceReplayGuard replayGuard;
    private final Clock clock;

    public InternalAfterSaleCommandAuthenticationFilter(final String secret,
            final InternalServiceNonceReplayGuard replayGuard) {
        this(secret, replayGuard, Clock.systemUTC());
    }

    InternalAfterSaleCommandAuthenticationFilter(final String secret,
            final InternalServiceNonceReplayGuard replayGuard, final Clock clock) {
        this.signer = new InternalServiceRequestSigner(secret);
        this.replayGuard = replayGuard;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(final HttpServletRequest request, final HttpServletResponse response,
            final FilterChain filterChain) throws ServletException, IOException {
        if (!isReceiptCommand(request)) {
            filterChain.doFilter(request, response);
            return;
        }
        final CachedBodyRequest cachedRequest = new CachedBodyRequest(request);
        final String service = request.getHeader(InternalServiceAuthHeaders.SERVICE);
        final String purpose = request.getHeader(InternalServiceAuthHeaders.PURPOSE);
        final String nonce = request.getHeader(InternalServiceAuthHeaders.NONCE);
        final long timestamp = parseTimestamp(request.getHeader(InternalServiceAuthHeaders.TIMESTAMP));
        final String signature = request.getHeader(InternalServiceAuthHeaders.SIGNATURE);
        final String bodySha256 = signer.sha256(cachedRequest.body());
        if (!SERVICE_NAME.equals(service)
                || !InternalAfterSaleCommandPurpose.RESERVATION_RECEIPT.equals(purpose)
                || !signer.verify(signature, service, purpose, request.getMethod(), request.getRequestURI(),
                        timestamp, nonce, bodySha256)
                || !replayGuard.accept(service, nonce, timestamp, clock.millis())) {
            reject(response);
            return;
        }
        try {
            authenticate();
            filterChain.doFilter(cachedRequest, response);
        } finally {
            DataScopeContext.clear();
            SecurityContextHolder.clearContext();
        }
    }

    private boolean isReceiptCommand(final HttpServletRequest request) {
        return "POST".equalsIgnoreCase(request.getMethod())
                && RECEIPT_PATH.matcher(request.getRequestURI()).matches();
    }

    private void authenticate() {
        final UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                new MallLoginUser(0L, SERVICE_NAME, "internal"), null,
                Set.of(new SimpleGrantedAuthority(AUTHORITY)));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        final DataScopeContext.DataScope dataScope = new DataScopeContext.DataScope();
        dataScope.setAccountId(0L);
        dataScope.setAllPlatform(true);
        DataScopeContext.set(dataScope);
    }

    private long parseTimestamp(final String value) {
        try {
            return Long.parseLong(value);
        } catch (final RuntimeException ex) {
            return Long.MIN_VALUE;
        }
    }

    private void reject(final HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.getWriter().write("{\"code\":\"401\",\"message\":\"内部服务签名无效\"}");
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
            final Charset charset = StringUtils.hasText(getCharacterEncoding())
                    ? Charset.forName(getCharacterEncoding()) : StandardCharsets.UTF_8;
            return new BufferedReader(new InputStreamReader(getInputStream(), charset));
        }
    }
}
