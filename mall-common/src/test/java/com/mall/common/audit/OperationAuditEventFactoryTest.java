package com.mall.common.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.mall.common.event.EventEnvelope;
import com.mall.common.security.DataScopeContext;
import com.mall.common.security.MallLoginUser;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class OperationAuditEventFactoryTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
        DataScopeContext.clear();
    }

    @Test
    void successBuildsAuthenticatedScopeWithoutSensitiveRequestValues() {
        final MallLoginUser user = new MallLoginUser(11L, "station", "role-workbench-h5", 4L, 720001L);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                user, null, Set.of(new SimpleGrantedAuthority("station:withdraw:apply"))));
        final DataScopeContext.DataScope scope = new DataScopeContext.DataScope();
        scope.setStationIds(Set.of(720001L));
        scope.setCityIds(Set.of(440100L));
        DataScopeContext.set(scope);

        final EventEnvelope event = OperationAuditEventFactory.success(
                "station:withdraw:apply", "WITHDRAW", "WD001", "10", "20",
                "request-1", "提现申请冻结");

        assertEquals("OPERATION_AUDIT", event.getEventType());
        @SuppressWarnings("unchecked")
        final Map<String, Object> payload = (Map<String, Object>) event.getPayload();
        assertEquals(11L, payload.get("accountId"));
        assertEquals(4L, payload.get("subjectType"));
        assertEquals(720001L, payload.get("subjectId"));
        assertEquals("station:withdraw:apply", payload.get("authority"));
        assertEquals("SUCCESS", payload.get("result"));
        assertFalse(payload.containsKey("receiveAccountNo"));
        assertFalse(payload.containsKey("token"));
    }

    @Test
    void failureRecordsErrorWithoutRequestBodyOrSecrets() {
        final MallLoginUser user = new MallLoginUser(11L, "station", "role-workbench-h5", 4L, 720001L);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                user, null, Set.of()));

        final EventEnvelope event = OperationAuditEventFactory.failure(
                "station:withdraw:apply", "WITHDRAW", "/api/station/finance/withdraws",
                "request-2", "HTTP_400");

        @SuppressWarnings("unchecked")
        final Map<String, Object> payload = (Map<String, Object>) event.getPayload();
        assertEquals("FAILED", payload.get("result"));
        assertEquals("HTTP_400", payload.get("failReason"));
        assertFalse(payload.containsKey("requestBody"));
        assertFalse(payload.containsKey("receiveAccountNo"));
    }
}
