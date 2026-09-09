package com.mall.payment.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.payment.dto.RefundTradeDTO;
import com.mall.common.page.PageResult;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.payment.service.RefundTradeService;
import com.mall.payment.service.PaymentCommandService;
import com.mall.payment.service.RefundRecoveryService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.beans.BeanWrapperImpl;
import org.mockito.ArgumentCaptor;

@WebMvcTest(RefundTradeController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@TestPropertySource(properties = "mall.security.environment-mode=SANDBOX")
class RefundTradeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RefundTradeService refundTradeService;

    @MockBean
    private PaymentCommandService paymentCommandService;

    @MockBean
    private RefundRecoveryService refundRecoveryService;

    @Test
    void pageRefunds_success() throws Exception {
        final RefundTradeDTO refundDTO = new RefundTradeDTO();
        refundDTO.setId(766001L);
        refundDTO.setRefundNo("RF_TEST_WAIT");
        when(refundTradeService.pageRefunds(any())).thenReturn(PageResult.of(1L, List.of(refundDTO)));

        mockMvc.perform(get("/api/payment/refunds")
                        .param("refundStatus", "10")
                        .with(user("tester").authorities(() -> "payment:refund:view")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].refundNo").value("RF_TEST_WAIT"))
                .andExpect(jsonPath("$.data.list[0].environmentMode").value("SANDBOX"));
    }

    @Test
    void pageRefunds_invalidPageSize_returnParamError() throws Exception {
        mockMvc.perform(get("/api/payment/refunds")
                        .param("pageSize", "201")
                        .with(user("tester").authorities(() -> "payment:refund:view")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.message").value("pageSize:每页数量不能超过200"));
    }

    @Test
    void pageRefundsBindsRefundNoAsAnExactCorrelationKey() throws Exception {
        when(refundTradeService.pageRefunds(any())).thenReturn(PageResult.of(0L, List.of()));

        mockMvc.perform(get("/api/payment/refunds")
                        .param("refundNo", "RF-SBX-1001")
                        .param("afterSaleId", "9001")
                        .param("orderId", "8001")
                        .with(user("tester").authorities(() -> "payment:refund:view")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));

        final ArgumentCaptor<com.mall.api.payment.vo.RefundTradeQueryVO> query =
                ArgumentCaptor.forClass(com.mall.api.payment.vo.RefundTradeQueryVO.class);
        verify(refundTradeService).pageRefunds(query.capture());
        assertEquals("RF-SBX-1001", new BeanWrapperImpl(query.getValue()).getPropertyValue("refundNo"));
        assertEquals(9001L, query.getValue().getAfterSaleId());
        assertEquals(8001L, query.getValue().getOrderId());
    }

    @Test
    void internalRecoverDelegatesToPaymentOwnedRecoveryCommand() throws Exception {
        when(refundRecoveryService.recover("JOB-REFUND-1")).thenReturn(2);

        mockMvc.perform(post("/api/payment/refunds/internal/recover")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"idempotentKey\":\"JOB-REFUND-1\"}")
                        .with(user("mall-job").authorities(() -> "payment:refund:recover-internal")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data").value(2));
    }
}
