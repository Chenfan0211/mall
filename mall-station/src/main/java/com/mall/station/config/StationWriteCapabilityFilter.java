package com.mall.station.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Fails closed for station writes that still require a real-environment gate.
 * Test/component profiles remain unaffected so state-machine tests can run.
 */
public final class StationWriteCapabilityFilter extends OncePerRequestFilter {

    private final boolean protectedProfile;
    private final Map<String, Capability> capabilities;

    public StationWriteCapabilityFilter(final Environment environment) {
        this.protectedProfile = environment.acceptsProfiles(Profiles.of("sandbox", "prod"));
        this.capabilities = new LinkedHashMap<>();
        capabilities.put("^/api/station/base/leaves(?:/[^/]+/cancel)?$",
                capability(environment, "mall.station.write.leave-enabled", "自提点休假能力未开放"));
        capabilities.put("^/api/station/finance/withdraws(?:/[^/]+/cancel)?$",
                capability(environment, "mall.station.write.withdraw-enabled", "提现申请与撤回能力未开放"));
        capabilities.put("^/api/station/workbench/exceptions$",
                capability(environment, "mall.station.write.exception-enabled", "异常上报能力未开放"));
        capabilities.put("^/api/station/orders/[^/]+/items/[^/]+/pickup$",
                capability(environment, "mall.station.write.pickup-enabled", "商品核销能力未开放"));
        capabilities.put("^/api/station/workbench/delivery-stations/[^/]+/arrival-confirm$",
                new Capability(false, "自提点额外到货确认已下线，司机签到即完成签收"));
    }

    @Override
    protected void doFilterInternal(final HttpServletRequest request, final HttpServletResponse response,
            final FilterChain filterChain) throws ServletException, IOException {
        if (!protectedProfile || !"POST".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }
        final Capability matched = capabilities.entrySet().stream()
                .filter(entry -> request.getRequestURI().matches(entry.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
        if (matched == null || matched.enabled()) {
            filterChain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"code\":\"503\",\"message\":\"" + matched.message() + "\"}");
    }

    private static Capability capability(final Environment environment, final String key, final String message) {
        return new Capability(environment.getProperty(key, Boolean.class, false), message);
    }

    private record Capability(boolean enabled, String message) { }
}
