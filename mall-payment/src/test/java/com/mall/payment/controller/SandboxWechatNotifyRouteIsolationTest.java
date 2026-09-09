package com.mall.payment.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.common.web.GlobalExceptionHandler;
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

@WebMvcTest(WechatPaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@ActiveProfiles("sandbox")
class SandboxWechatNotifyRouteIsolationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WechatPaymentService wechatPaymentService;

    @Test
    void sandboxDoesNotExposeRealWechatNotificationRoutes() throws Exception {
        for (final String path : java.util.List.of(
                "/api/payment/wechat/transactions/notify",
                "/api/payment/wechat/refunds/notify")) {
            mockMvc.perform(post(path)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isNotFound());
        }
    }
}
