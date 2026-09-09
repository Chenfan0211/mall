package com.mall.report.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.common.page.PageResult;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.report.dto.ReportSnapshotDTO;
import com.mall.report.service.ReportReadService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReportReadController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, ReportReadControllerTest.TestConfig.class})
class ReportReadControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ReportReadService reportReadService;

    @EnableMethodSecurity
    static class TestConfig {
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void snapshots_success() throws Exception {
        final ReportSnapshotDTO row = new ReportSnapshotDTO(1L, "RPT-001", 1L, LocalDate.of(2026, 8, 7),
                null, null, null, null, "{}", 1L, null);
        when(reportReadService.snapshots(anyLong(), anyLong(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(PageResult.of(1L, List.of(row)));
        authenticate("report:snapshot:view");

        mockMvc.perform(get("/api/report/snapshots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.list[0].snapshotNo").value("RPT-001"));
    }

    @Test
    void snapshots_withoutPermission_forbidden() throws Exception {
        authenticate("unused");

        mockMvc.perform(get("/api/report/snapshots"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("403"));
    }

    @Test
    void snapshots_invalidPageSize_returnParamError() throws Exception {
        authenticate("report:snapshot:view");

        mockMvc.perform(get("/api/report/snapshots").param("pageSize", "201"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"));
    }

    private void authenticate(final String authority) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "tester", null, List.of(new SimpleGrantedAuthority(authority))));
    }
}
