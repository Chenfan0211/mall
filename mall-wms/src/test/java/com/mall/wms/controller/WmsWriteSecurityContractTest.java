package com.mall.wms.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.wms.dto.OutboundRecheckDTO;
import com.mall.common.security.MallLoginUser;
import com.mall.common.security.PortalAuthorization;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.wms.service.WmsOutboundService;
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

@WebMvcTest(WmsOutboundController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, WmsWriteSecurityContractTest.TestConfig.class})
class WmsWriteSecurityContractTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WmsOutboundService wmsOutboundService;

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
    void completeRecheck_warehousePortalWithoutButtonPermission_forbidden() throws Exception {
        authenticateWarehouseUser("wms:pick:complete");

        mockMvc.perform(post("/api/wms/outbound/rechecks/786201/complete")
                        .contentType("application/json")
                        .content("{\"idempotentKey\":\"RECHECK-786201-DENIED\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("403"));
    }

    @Test
    void completeRecheck_warehousePortalWithButtonPermission_success() throws Exception {
        final OutboundRecheckDTO dto = new OutboundRecheckDTO();
        dto.setId(786201L);
        dto.setStatus(30L);
        when(wmsOutboundService.completeRecheck(eq(786201L), any())).thenReturn(dto);
        authenticateWarehouseUser("wms:recheck:complete");

        mockMvc.perform(post("/api/wms/outbound/rechecks/786201/complete")
                        .contentType("application/json")
                        .content("{\"idempotentKey\":\"RECHECK-786201-ALLOWED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(30));
    }

    private void authenticateWarehouseUser(final String authority) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new MallLoginUser(700010L, "test_wms_loader", "warehouse-h5", 3L, 50001L),
                null,
                List.of(new SimpleGrantedAuthority(authority))));
    }
}
