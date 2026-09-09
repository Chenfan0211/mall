package com.mall.common.security;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import java.util.Collection;
import java.util.stream.Collectors;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Copies the authenticated subject and complete data scope before signing an internal relay. */
public final class CurrentIdentityRelayHeaders {

    private CurrentIdentityRelayHeaders() { }

    public static void apply(final HttpHeaders headers, final String method, final String path,
            final Object body, final String relaySecret) {
        apply(headers, method, path, body, relaySecret, null);
    }

    public static void apply(final HttpHeaders headers, final String method, final String path,
            final Object body, final String relaySecret, final String additionalAuthority) {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof MallLoginUser user)
                || user.getAccountId() == null || user.getSubjectType() == null || user.getSubjectId() == null) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "未获取到可信登录主体");
        }
        headers.set(AuthHeaderNames.ACCOUNT_ID, String.valueOf(user.getAccountId()));
        headers.set(AuthHeaderNames.SUBJECT_TYPE, String.valueOf(user.getSubjectType()));
        headers.set(AuthHeaderNames.SUBJECT_ID, String.valueOf(user.getSubjectId()));
        headers.set(AuthHeaderNames.USERNAME, user.getUsername());
        headers.set(AuthHeaderNames.PORTAL_CODE, user.getPortalCode());
        final java.util.LinkedHashSet<String> authorities = authentication.getAuthorities().stream()
                .map(item -> item.getAuthority()).collect(Collectors.toCollection(java.util.LinkedHashSet::new));
        if (org.springframework.util.StringUtils.hasText(additionalAuthority)) {
            authorities.add(additionalAuthority);
        }
        headers.set(AuthHeaderNames.AUTHORITIES, String.join(",", authorities));
        final DataScopeContext.DataScope scope = DataScopeContext.get();
        if (scope != null) {
            headers.set(AuthHeaderNames.ALL_PLATFORM, String.valueOf(scope.isAllPlatform()));
            setIds(headers, AuthHeaderNames.CITY_IDS, scope.getCityIds());
            setIds(headers, AuthHeaderNames.SUPPLIER_IDS, scope.getSupplierIds());
            setIds(headers, AuthHeaderNames.STATION_IDS, scope.getStationIds());
            setIds(headers, AuthHeaderNames.WAREHOUSE_IDS, scope.getWarehouseIds());
            setIds(headers, AuthHeaderNames.DRIVER_IDS, scope.getDriverIds());
            setIds(headers, AuthHeaderNames.LEADER_IDS, scope.getLeaderIds());
        }
        InternalRelayHeaders.apply(headers, method, path, body, relaySecret);
    }

    private static void setIds(final HttpHeaders headers, final String name, final Collection<Long> values) {
        if (values != null && !values.isEmpty()) {
            headers.set(name, values.stream().sorted().map(String::valueOf).collect(Collectors.joining(",")));
        }
    }
}
