package com.mall.system.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.common.page.PageResult;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.system.dto.SystemConfigDTO;
import com.mall.system.service.SystemReadService;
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

@WebMvcTest(SystemReadController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, SystemReadControllerTest.TestConfig.class})
class SystemReadControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SystemReadService systemReadService;

    @EnableMethodSecurity
    static class TestConfig {
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void pageConfigs_success() throws Exception {
        final SystemConfigDTO row = new SystemConfigDTO(1L, "risk.refund", "Refund risk", "0.03",
                1L, null, 1L, 1L, null, null);
        when(systemReadService.pageConfigs(anyLong(), anyLong(), any(), any(), any(), any()))
                .thenReturn(PageResult.of(1L, List.of(row)));
        authenticate("system:config:view");

        mockMvc.perform(get("/api/system/configs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.list[0].configCode").value("risk.refund"));
    }

    @Test
    void pageConfigs_withoutPermission_forbidden() throws Exception {
        authenticate("unused");

        mockMvc.perform(get("/api/system/configs"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("403"));
    }

    @Test
    void pageConfigs_invalidPageSize_returnParamError() throws Exception {
        authenticate("system:config:view");

        mockMvc.perform(get("/api/system/configs").param("pageSize", "201"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"));
    }

    private void authenticate(final String authority) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "tester", null, List.of(new SimpleGrantedAuthority(authority))));
    }
}
