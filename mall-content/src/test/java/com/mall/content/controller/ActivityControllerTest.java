package com.mall.content.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.common.page.PageResult;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.content.dto.ActivityDTO;
import com.mall.content.service.ActivityService;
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

@WebMvcTest(ActivityController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, ActivityControllerTest.TestConfig.class})
class ActivityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ActivityService activityService;

    @EnableMethodSecurity
    static class TestConfig {
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void page_success() throws Exception {
        final ActivityDTO row = new ActivityDTO(1L, "ACT-001", "FRESH", "Fresh picks", 1L,
                null, null, null, null, null, 1L, null, null);
        when(activityService.page(anyLong(), anyLong(), any(), any(), any(), any(), any()))
                .thenReturn(PageResult.of(1L, List.of(row)));
        authenticate("content:activity:view");

        mockMvc.perform(get("/api/content/activities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.list[0].activityNo").value("ACT-001"));
    }

    @Test
    void page_withoutPermission_forbidden() throws Exception {
        authenticate("unused");

        mockMvc.perform(get("/api/content/activities"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("403"));
    }

    @Test
    void page_invalidPageSize_returnParamError() throws Exception {
        authenticate("content:activity:view");

        mockMvc.perform(get("/api/content/activities").param("pageSize", "201"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"));
    }

    private void authenticate(final String authority) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "tester", null, List.of(new SimpleGrantedAuthority(authority))));
    }
}
