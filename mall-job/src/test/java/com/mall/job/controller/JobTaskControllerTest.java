package com.mall.job.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.common.page.PageResult;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.job.dto.JobTaskDTO;
import com.mall.job.service.JobTaskQueryService;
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

@WebMvcTest(JobTaskController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, JobTaskControllerTest.TestConfig.class})
class JobTaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JobTaskQueryService taskQueryService;

    @EnableMethodSecurity
    static class TestConfig {
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void pageTasks_success() throws Exception {
        final JobTaskDTO row = new JobTaskDTO(1L, "TASK-001", "REPORT_SUMMARY", "Report summary",
                null, null, 0L, null, 1L, null, null, null);
        when(taskQueryService.pageTasks(anyLong(), anyLong(), any(), any(), any()))
                .thenReturn(PageResult.of(1L, List.of(row)));
        authenticate("system:task:view");

        mockMvc.perform(get("/api/job/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.list[0].taskCode").value("REPORT_SUMMARY"));
    }

    @Test
    void pageTasks_withoutPermission_forbidden() throws Exception {
        authenticate("unused");

        mockMvc.perform(get("/api/job/tasks"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("403"));
    }

    @Test
    void pageTasks_invalidPageNum_returnParamError() throws Exception {
        authenticate("system:task:view");

        mockMvc.perform(get("/api/job/tasks").param("pageNum", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"));
    }

    private void authenticate(final String authority) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "tester", null, List.of(new SimpleGrantedAuthority(authority))));
    }
}
