package com.mall.notify.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.common.page.PageResult;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.notify.dto.MessageRecordDTO;
import com.mall.notify.service.MessageRecordService;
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

@WebMvcTest(MessageRecordController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, MessageRecordControllerTest.TestConfig.class})
class MessageRecordControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MessageRecordService messageRecordService;

    @EnableMethodSecurity
    static class TestConfig {
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void page_success() throws Exception {
        final MessageRecordDTO row = new MessageRecordDTO(1L, "MSG-001", null, null, null, 1L,
                "Arrival notice", null, null, null, 0L, 1L, null, null);
        when(messageRecordService.page(anyLong(), anyLong(), any(), any(), any(), any(), any()))
                .thenReturn(PageResult.of(1L, List.of(row)));
        authenticate("notify:message:view");

        mockMvc.perform(get("/api/notify/messages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.list[0].msgNo").value("MSG-001"));
    }

    @Test
    void page_withoutPermission_forbidden() throws Exception {
        authenticate("unused");

        mockMvc.perform(get("/api/notify/messages"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("403"));
    }

    @Test
    void page_invalidPageSize_returnParamError() throws Exception {
        authenticate("notify:message:view");

        mockMvc.perform(get("/api/notify/messages").param("pageSize", "201"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"));
    }

    private void authenticate(final String authority) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "tester", null, List.of(new SimpleGrantedAuthority(authority))));
    }
}
