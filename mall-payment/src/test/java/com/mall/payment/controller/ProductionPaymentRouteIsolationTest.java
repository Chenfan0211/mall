package com.mall.payment.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.common.web.GlobalExceptionHandler;
import com.mall.payment.service.PaymentCommandService;
import com.mall.payment.service.SandboxPaymentConfirmationService;
import com.mall.payment.service.WechatPaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({SandboxPaymentController.class, WechatTestPaymentController.class,
        PaymentSimulationController.class, RefundTestTradeController.class})
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@ActiveProfiles("prod")
class ProductionPaymentRouteIsolationTest {
    @Autowired private MockMvc mockMvc;
    @MockBean private SandboxPaymentConfirmationService sandboxService;
    @MockBean private WechatPaymentService wechatPaymentService;
    @MockBean private PaymentCommandService paymentCommandService;

    @Test
    void productionDoesNotExposeSandboxOrLegacySimulationWrites() throws Exception {
        for (final String path : java.util.List.of(
                "/api/user/orders/100/payments/PAY-100/sandbox-confirm",
                "/api/payment/wechat/prepay",
                "/api/payment/trades/callback",
                "/api/payment/refunds/1/execute")) {
            mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"idempotentKey\":\"prod-probe\"}"))
                    .andExpect(status().isNotFound());
        }
    }
}
