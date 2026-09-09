package com.mall.payment.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.payment.dto.WechatPrepayDTO;
import com.mall.payment.service.WechatPaymentService;
import com.mall.common.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;

@WebMvcTest(WechatTestPaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@ActiveProfiles("test")
class WechatPaymentControllerTest {
    @Autowired private MockMvc mockMvc;
    @MockBean private WechatPaymentService service;

    @Test
    void prepay_returnsWechatRequestPaymentFields() throws Exception {
        final WechatPrepayDTO dto = new WechatPrepayDTO();
        dto.setPayNo("PAY-1");
        dto.setAppId("wx-app");
        dto.setTimeStamp("1700000000");
        dto.setNonceStr("nonce");
        dto.setPackageValue("prepay_id=wx-prepay");
        dto.setSignType("RSA");
        dto.setPaySign("signature");
        when(service.prepay(any())).thenReturn(dto);

        mockMvc.perform(post("/api/payment/wechat/prepay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"payNo\":\"PAY-1\",\"openId\":\"openid\",\"idempotentKey\":\"idem\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.packageValue").value("prepay_id=wx-prepay"))
                .andExpect(jsonPath("$.data.paySign").value("signature"));
    }

    @Test
    void legacyController_isTestProfileOnly() {
        final org.springframework.context.annotation.Profile profile =
                WechatTestPaymentController.class.getAnnotation(org.springframework.context.annotation.Profile.class);
        org.junit.jupiter.api.Assertions.assertArrayEquals(new String[] {"test"}, profile.value());
        final org.springframework.context.annotation.Profile simulationProfile =
                PaymentSimulationController.class.getAnnotation(org.springframework.context.annotation.Profile.class);
        org.junit.jupiter.api.Assertions.assertArrayEquals(new String[] {"test"}, simulationProfile.value());
    }

}
