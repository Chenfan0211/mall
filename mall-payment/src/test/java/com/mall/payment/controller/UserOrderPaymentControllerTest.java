package com.mall.payment.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.common.security.MallLoginUser;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.payment.service.WechatPaymentService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserOrderPaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@TestPropertySource(properties = "mall.security.environment-mode=SANDBOX")
class UserOrderPaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WechatPaymentService paymentService;

    @Test
    void queryAddsTrustedEnvironmentModeForSandboxAudit() throws Exception {
        final PaymentTradeDTO trade = new PaymentTradeDTO();
        trade.setPayNo("PAY-SBX-100");
        trade.setOrderId(100L);
        when(paymentService.queryForUser(100L, "PAY-SBX-100", 740001L)).thenReturn(trade);
        final var principal = new UsernamePasswordAuthenticationToken(
                new MallLoginUser(740001L, "buyer", "user", 6L, 740001L), null, List.of());

        mockMvc.perform(get("/api/user/orders/100/payments/PAY-SBX-100").principal(principal))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.environmentMode").value("SANDBOX"));
    }
}
