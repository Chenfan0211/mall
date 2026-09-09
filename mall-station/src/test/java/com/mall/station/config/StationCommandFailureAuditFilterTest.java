package com.mall.station.config;

import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.station.service.StationFailureAuditService;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class StationCommandFailureAuditFilterTest {

    @Test
    void failedWithdrawCapturesOnlyIdempotentKeyForIndependentAudit() throws Exception {
        final StationFailureAuditService auditService = Mockito.mock(StationFailureAuditService.class);
        final StationCommandFailureAuditFilter filter = new StationCommandFailureAuditFilter(
                auditService, new ObjectMapper());
        final MockHttpServletRequest request = new MockHttpServletRequest("POST",
                "/api/station/finance/withdraws");
        request.setContentType("application/json");
        request.setContent(("{\"idempotentKey\":\"withdraw-1\","
                + "\"receiveAccountNo\":\"622200000001\"}").getBytes(StandardCharsets.UTF_8));
        final MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (wrapped, result) -> {
            wrapped.getInputStream().readAllBytes();
            ((jakarta.servlet.http.HttpServletResponse) result).setStatus(409);
        });

        verify(auditService).recordFailure("station:withdraw:apply", "WITHDRAW",
                "/api/station/finance/withdraws", "withdraw-1", 409);
    }
}
