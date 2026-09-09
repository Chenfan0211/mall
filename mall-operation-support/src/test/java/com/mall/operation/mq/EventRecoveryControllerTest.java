package com.mall.operation.mq;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.Result;
import com.mall.common.security.MallLoginUser;
import java.lang.reflect.Method;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class EventRecoveryControllerTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void recoverOutbox_usesAuthenticatedOperatorAndExactPermission() throws Exception {
        final EventRecoveryService service = mock(EventRecoveryService.class);
        final EventRecoveryService.RecoveryResult recovered =
                new EventRecoveryService.RecoveryResult(true, "DEAD_LETTER", "PENDING", "已恢复");
        when(service.recoverOutbox(5L, "MQ 故障已排除", 9005L, "ops-admin")).thenReturn(recovered);
        final MallLoginUser loginUser = new MallLoginUser(9005L, "ops-admin", "admin");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null));
        final EventRecoveryController controller = new EventRecoveryController(service);

        final Result<EventRecoveryService.RecoveryResult> result = controller.recoverOutbox(
                5L, new EventRecoveryRequest("MQ 故障已排除"));

        assertEquals("0", result.getCode());
        assertEquals(recovered, result.getData());
        verify(service).recoverOutbox(5L, "MQ 故障已排除", 9005L, "ops-admin");
        final Method method = EventRecoveryController.class.getMethod(
                "recoverOutbox", Long.class, EventRecoveryRequest.class);
        assertEquals("hasAuthority('operation:event-recovery:execute')",
                method.getAnnotation(PreAuthorize.class).value());
    }

    @Test
    void recoverConsume_withoutAuthenticatedOperator_isRejectedBeforeRecovery() {
        final EventRecoveryService service = mock(EventRecoveryService.class);
        final EventRecoveryController controller = new EventRecoveryController(service);

        assertThrows(BusinessException.class, () -> controller.recoverConsume(
                6L, new EventRecoveryRequest("下游服务已恢复")));
    }
}
