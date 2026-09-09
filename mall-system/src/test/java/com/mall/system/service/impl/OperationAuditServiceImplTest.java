package com.mall.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventEnvelope;
import com.mall.system.entity.SysOperationLog;
import com.mall.system.mapper.SysOperationLogMapper;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OperationAuditServiceImplTest {

    @Mock
    private SysOperationLogMapper mapper;

    @Test
    void recordsSanitizedOperationAuditPayload() {
        when(mapper.insert(any(SysOperationLog.class))).thenReturn(1);
        final OperationAuditServiceImpl service = new OperationAuditServiceImpl(
                mapper, new ObjectMapper().findAndRegisterModules());
        final EventEnvelope event = new EventEnvelope("AUDIT-1", "trace-1", "AUDIT:WITHDRAW:WD1",
                "OPERATION_AUDIT", 1, LocalDateTime.now(), Map.ofEntries(
                        Map.entry("accountId", 11L),
                        Map.entry("subjectType", 4L),
                        Map.entry("subjectId", 720001L),
                        Map.entry("portalCode", "role-workbench-h5"),
                        Map.entry("authority", "station:withdraw:apply"),
                        Map.entry("dataScope", Map.of("stationIds", java.util.List.of(720001L))),
                        Map.entry("idempotentKey", "request-1"),
                        Map.entry("bizType", "WITHDRAW"),
                        Map.entry("bizNo", "WD1"),
                        Map.entry("beforeStatus", "NONE"),
                        Map.entry("afterStatus", "WAIT_AUDIT"),
                        Map.entry("result", "SUCCESS"),
                        Map.entry("reason", "提现申请冻结")));

        service.record(event, "SANDBOX");

        final ArgumentCaptor<SysOperationLog> captor = ArgumentCaptor.forClass(SysOperationLog.class);
        verify(mapper).insert(captor.capture());
        final SysOperationLog row = captor.getValue();
        assertEquals("AUDIT-1", row.getLogNo());
        assertEquals(720001L, row.getSubjectId());
        assertEquals("station:withdraw:apply", row.getAuthority());
        assertEquals("request-1", row.getIdempotentKey());
        assertEquals("SANDBOX", row.getEnvironmentMode());
        assertEquals(1L, row.getResultStatus());
    }
}
