package com.mall.wms.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.common.security.MallLoginUser;
import com.mall.common.security.PortalAuthorization;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.wms.service.WmsInboundService;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(WmsInboundCommandController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, WmsInboundCommandSecurityContractTest.TestConfig.class})
class WmsInboundCommandSecurityContractTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WmsInboundService inboundService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @EnableMethodSecurity
    static class TestConfig {

        @Bean
        PortalAuthorization portalAuthorization() {
            return new PortalAuthorization();
        }
    }

    @Test
    void confirmPutaway_warehousePortalWithoutPutawayPermission_forbidden() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new MallLoginUser(700009L, "test_wms_picker", "warehouse-h5", 3L, 50001L),
                null,
                List.of(new SimpleGrantedAuthority("wms:pick:complete"))));

        mockMvc.perform(post("/api/wms/inbounds/putaway-tasks/786201/confirm")
                        .contentType("application/json")
                        .content("{\"idempotentKey\":\"PUTAWAY-786201-DENIED\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("403"));
    }
}
