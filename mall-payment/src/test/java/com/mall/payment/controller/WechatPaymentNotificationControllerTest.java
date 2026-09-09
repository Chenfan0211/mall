package com.mall.payment.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.common.web.GlobalExceptionHandler;
import com.mall.payment.service.WechatPaymentService;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@WebMvcTest(WechatPaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@ActiveProfiles("prod")
class WechatPaymentNotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WechatPaymentService service;

    @Test
    void realWechatNotificationControllerIsProductionOnly() {
        final Profile profile = WechatPaymentController.class.getAnnotation(Profile.class);
        org.junit.jupiter.api.Assertions.assertArrayEquals(new String[] {"prod"}, profile.value());

        final RequestMapping classMapping = WechatPaymentController.class.getAnnotation(RequestMapping.class);
        org.junit.jupiter.api.Assertions.assertArrayEquals(
                new String[] {"/api/payment/wechat"}, classMapping.value());
        final Set<String> postMappings = Arrays.stream(WechatPaymentController.class.getDeclaredMethods())
                .map(method -> method.getAnnotation(PostMapping.class))
                .filter(mapping -> mapping != null)
                .flatMap(mapping -> Arrays.stream(mapping.value()))
                .collect(Collectors.toSet());
        org.junit.jupiter.api.Assertions.assertEquals(
                Set.of("/transactions/notify", "/refunds/notify"), postMappings);
    }

    @Test
    void transactionNotifyReturnsWechatSuccessEnvelope() throws Exception {
        mockMvc.perform(post("/api/payment/wechat/transactions/notify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("成功"));
    }
}
