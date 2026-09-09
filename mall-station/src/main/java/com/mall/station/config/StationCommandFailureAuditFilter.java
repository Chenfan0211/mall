package com.mall.station.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.station.service.StationFailureAuditService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;

/** Persists rejected high-risk station commands in an independent transaction. */
public final class StationCommandFailureAuditFilter extends OncePerRequestFilter {

    private final StationFailureAuditService auditService;
    private final ObjectMapper objectMapper;
    private final List<Route> routes = List.of(
            new Route("^/api/station/base/leaves$", "station:leave:apply", "STATION_LEAVE"),
            new Route("^/api/station/base/leaves/[^/]+/cancel$", "station:leave:cancel", "STATION_LEAVE"),
            new Route("^/api/station/finance/withdraws$", "station:withdraw:apply", "WITHDRAW"),
            new Route("^/api/station/finance/withdraws/[^/]+/cancel$", "station:withdraw:cancel", "WITHDRAW"),
            new Route("^/api/station/workbench/exceptions$", "station:exception:report", "STATION_EXCEPTION"),
            new Route("^/api/station/orders/[^/]+/items/[^/]+/pickup$", "station:order:pickup", "ORDER_ITEM_DELIVERY"));

    public StationCommandFailureAuditFilter(final StationFailureAuditService auditService,
            final ObjectMapper objectMapper) {
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(final HttpServletRequest request, final HttpServletResponse response,
            final FilterChain filterChain) throws ServletException, IOException {
        final Route route = "POST".equalsIgnoreCase(request.getMethod()) ? match(request.getRequestURI()) : null;
        if (route == null) {
            filterChain.doFilter(request, response);
            return;
        }
        final ContentCachingRequestWrapper wrapped = new ContentCachingRequestWrapper(request);
        filterChain.doFilter(wrapped, response);
        if (response.getStatus() >= 400) {
            auditService.recordFailure(route.authority(), route.bizType(), request.getRequestURI(),
                    idempotentKey(wrapped), response.getStatus());
        }
    }

    private Route match(final String uri) {
        return routes.stream().filter(route -> uri.matches(route.pattern())).findFirst().orElse(null);
    }

    private String idempotentKey(final ContentCachingRequestWrapper request) {
        final byte[] content = request.getContentAsByteArray();
        if (content.length == 0) return null;
        try {
            final JsonNode value = objectMapper.readTree(new String(content, StandardCharsets.UTF_8))
                    .get("idempotentKey");
            return value == null || !value.isTextual() || !StringUtils.hasText(value.asText())
                    ? null : value.asText();
        } catch (final IOException ignoredMalformedBody) {
            return null;
        }
    }

    private record Route(String pattern, String authority, String bizType) { }
}
