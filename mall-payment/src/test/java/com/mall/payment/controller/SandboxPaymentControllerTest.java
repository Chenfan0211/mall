package com.mall.payment.controller;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.vo.SandboxPaymentConfirmVO;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.payment.config.SecurityConfig;
import com.mall.payment.service.SandboxPaymentConfirmationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SandboxPaymentController.class)
@AutoConfigureMockMvc
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
@ActiveProfiles("sandbox")
class SandboxPaymentControllerTest {
    @Autowired private MockMvc mockMvc;
    @MockBean private SandboxPaymentConfirmationService service;

    @Test
    @WithMockUser(authorities = "user:payment:create")
    void confirmRouteRequiresOnlyIdempotentKeyAndReturnsStoredPaymentTrade() throws Exception {
        final PaymentTradeDTO result = new PaymentTradeDTO();
        result.setPayNo("PAY-100");
        result.setTradeStatus(30L);
        when(service.confirm(org.mockito.ArgumentMatchers.eq(100L),
                org.mockito.ArgumentMatchers.eq("PAY-100"), org.mockito.ArgumentMatchers.any()))
                .thenReturn(result);

        mockMvc.perform(post("/api/user/orders/100/payments/PAY-100/sandbox-confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idempotentKey\":\"confirm-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.payNo").value("PAY-100"))
                .andExpect(jsonPath("$.data.tradeStatus").value(30));
    }

    @Test
    @WithMockUser(authorities = "user:payment:create")
    void confirmRouteRejectsClientSuppliedAmountOrIdentityFields() throws Exception {
        mockMvc.perform(post("/api/user/orders/100/payments/PAY-100/sandbox-confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idempotentKey\":\"confirm-1\",\"payAmount\":0.01,"+
                                "\"userId\":8,\"openId\":\"attacker\",\"tradeStatus\":30}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"));

        verify(service, never()).confirm(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(SandboxPaymentConfirmVO.class));
    }

    @Test
    @WithMockUser(authorities = "user:payment:view")
    void confirmRouteRequiresPaymentCreatePermission() throws Exception {
        mockMvc.perform(post("/api/user/orders/100/payments/PAY-100/sandbox-confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idempotentKey\":\"confirm-1\"}"))
                .andExpect(status().isForbidden());
    }
}
