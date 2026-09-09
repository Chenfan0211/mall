package com.mall.common.audit;

import com.mall.common.event.EventEnvelope;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.security.DataScopeContext;
import com.mall.common.security.MallLoginUser;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Builds the minimal, sanitized payload persisted by the system audit consumer. */
public final class OperationAuditEventFactory {

    private OperationAuditEventFactory() {
    }

    public static EventEnvelope success(final String authority, final String bizType, final String bizNo,
            final String beforeStatus, final String afterStatus, final String idempotentKey,
            final String reason) {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof MallLoginUser user)) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "操作审计缺少认证主体");
        }
        if (!StringUtils.hasText(authority) || authentication.getAuthorities().stream()
                .noneMatch(granted -> authority.equals(granted.getAuthority()))) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "操作审计权限上下文不完整");
        }
        final String traceId = traceId();
        final Map<String, Object> payload = new LinkedHashMap<>();
        put(payload, "accountId", user.getAccountId());
        put(payload, "subjectType", user.getSubjectType());
        put(payload, "subjectId", user.getSubjectId());
        put(payload, "portalCode", user.getPortalCode());
        put(payload, "authority", authority);
        put(payload, "dataScope", scopePayload(DataScopeContext.get()));
        put(payload, "idempotentKey", idempotentKey);
        put(payload, "bizType", bizType);
        put(payload, "bizNo", bizNo);
        put(payload, "beforeStatus", beforeStatus);
        put(payload, "afterStatus", afterStatus);
        put(payload, "result", "SUCCESS");
        put(payload, "reason", reason);
        put(payload, "ip", clientIp());
        put(payload, "traceId", traceId);
        final String bizKey = String.join(":", "AUDIT", safe(bizType), safe(bizNo),
                safe(authority), safe(idempotentKey));
        return new EventEnvelope("AUDIT-" + UUID.randomUUID(), traceId, bizKey,
                "OPERATION_AUDIT", 1, LocalDateTime.now(), payload);
    }

    public static EventEnvelope failure(final String authority, final String bizType, final String bizNo,
            final String idempotentKey, final String failReason) {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof MallLoginUser user)) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "失败操作审计缺少认证主体");
        }
        final String traceId = traceId();
        final Map<String, Object> payload = new LinkedHashMap<>();
        put(payload, "accountId", user.getAccountId());
        put(payload, "subjectType", user.getSubjectType());
        put(payload, "subjectId", user.getSubjectId());
        put(payload, "portalCode", user.getPortalCode());
        put(payload, "authority", authority);
        put(payload, "dataScope", scopePayload(DataScopeContext.get()));
        put(payload, "idempotentKey", idempotentKey);
        put(payload, "bizType", bizType);
        put(payload, "bizNo", bizNo);
        put(payload, "result", "FAILED");
        put(payload, "failReason", failReason);
        put(payload, "ip", clientIp());
        put(payload, "traceId", traceId);
        final String nonce = UUID.randomUUID().toString();
        return new EventEnvelope("AUDIT-" + nonce, traceId,
                String.join(":", "AUDIT_FAILURE", safe(bizType), safe(bizNo), nonce),
                "OPERATION_AUDIT", 1, LocalDateTime.now(), payload);
    }

    private static Map<String, Object> scopePayload(final DataScopeContext.DataScope scope) {
        final Map<String, Object> value = new LinkedHashMap<>();
        if (scope == null) {
            return value;
        }
        value.put("allPlatform", scope.isAllPlatform());
        value.put("cityIds", scope.getCityIds());
        value.put("supplierIds", scope.getSupplierIds());
        value.put("stationIds", scope.getStationIds());
        value.put("warehouseIds", scope.getWarehouseIds());
        value.put("driverIds", scope.getDriverIds());
        value.put("leaderIds", scope.getLeaderIds());
        return value;
    }

    private static String traceId() {
        final HttpServletRequest request = request();
        if (request == null) {
            return null;
        }
        final String value = request.getHeader("X-Trace-Id");
        return StringUtils.hasText(value) ? value : null;
    }

    private static String clientIp() {
        final HttpServletRequest request = request();
        if (request == null) {
            return null;
        }
        final String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            return forwarded.split(",", 2)[0].trim();
        }
        return request.getRemoteAddr();
    }

    private static HttpServletRequest request() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest() : null;
    }

    private static void put(final Map<String, Object> target, final String key, final Object value) {
        if (value != null) {
            target.put(key, value);
        }
    }

    private static String safe(final String value) {
        return value == null ? "" : value.replace(':', '_');
    }
}
