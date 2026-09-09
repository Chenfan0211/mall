package com.mall.common.security;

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
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/** Verifies caller-specific signatures before delegated identity authentication runs. */
public final class InternalServiceCommandAuthenticationFilter extends OncePerRequestFilter {

    public record Policy(String method, Pattern path, String service, String purpose) {
        public Policy(final String method, final String path, final String service, final String purpose) {
            this(method, Pattern.compile(path), service, purpose);
        }
    }

    private final List<Policy> policies;
    private final Map<String, InternalServiceRequestSigner> signers;
    private final InternalServiceNonceReplayGuard replayGuard;
    private final Clock clock;

    public InternalServiceCommandAuthenticationFilter(final List<Policy> policies,
            final Map<String, String> callerSecrets, final InternalServiceNonceReplayGuard replayGuard) {
        this(policies, callerSecrets, replayGuard, Clock.systemUTC());
    }

    public InternalServiceCommandAuthenticationFilter(final List<Policy> policies,
            final Map<String, String> callerSecrets, final InternalServiceNonceReplayGuard replayGuard,
            final Clock clock) {
        this.policies = List.copyOf(policies);
        this.signers = callerSecrets.entrySet().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
                Map.Entry::getKey, entry -> new InternalServiceRequestSigner(entry.getValue())));
        this.replayGuard = replayGuard;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(final HttpServletRequest request, final HttpServletResponse response,
            final FilterChain filterChain) throws ServletException, IOException {
        final List<Policy> pathPolicies = policies.stream()
                .filter(candidate -> candidate.method().equalsIgnoreCase(request.getMethod())
                        && candidate.path().matcher(request.getRequestURI()).matches())
                .toList();
        if (pathPolicies.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }
        final CachedBodyRequest cached = new CachedBodyRequest(request);
        final String service = request.getHeader(InternalServiceAuthHeaders.SERVICE);
        final String purpose = request.getHeader(InternalServiceAuthHeaders.PURPOSE);
        final Policy policy = pathPolicies.stream()
                .filter(candidate -> candidate.service().equals(service))
                .findFirst().orElse(pathPolicies.get(0));
        final String nonce = request.getHeader(InternalServiceAuthHeaders.NONCE);
        final long timestamp = parseTimestamp(request.getHeader(InternalServiceAuthHeaders.TIMESTAMP));
        final InternalServiceRequestSigner signer = service == null ? null : signers.get(service);
        final String bodyDigest = signer == null ? null : signer.sha256(cached.body());
        final boolean accepted = policy.service().equals(service) && policy.purpose().equals(purpose)
                && signer != null && signer.verify(request.getHeader(InternalServiceAuthHeaders.SIGNATURE),
                        service, purpose, request.getMethod(), request.getRequestURI(), timestamp, nonce, bodyDigest)
                && replayGuard.accept(service, nonce, timestamp, clock.millis());
        if (!accepted) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType("application/json");
            response.getWriter().write("{\"code\":\"401\",\"message\":\"内部服务签名无效\"}");
            return;
        }
        filterChain.doFilter(cached, response);
    }

    private static long parseTimestamp(final String value) {
        if (!StringUtils.hasText(value)) return Long.MIN_VALUE;
        try { return Long.parseLong(value); } catch (RuntimeException ex) { return Long.MIN_VALUE; }
    }

    private static final class CachedBodyRequest extends HttpServletRequestWrapper {
        private final byte[] body;
        private CachedBodyRequest(final HttpServletRequest request) throws IOException {
            super(request);
            body = request.getInputStream().readAllBytes();
        }
        private byte[] body() { return body.clone(); }
        @Override public ServletInputStream getInputStream() {
            final ByteArrayInputStream input = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override public int read() { return input.read(); }
                @Override public boolean isFinished() { return input.available() == 0; }
                @Override public boolean isReady() { return true; }
                @Override public void setReadListener(final ReadListener listener) { }
            };
        }
        @Override public BufferedReader getReader() {
            final Charset charset = getCharacterEncoding() == null
                    ? StandardCharsets.UTF_8 : Charset.forName(getCharacterEncoding());
            return new BufferedReader(new InputStreamReader(getInputStream(), charset));
        }
    }
}
