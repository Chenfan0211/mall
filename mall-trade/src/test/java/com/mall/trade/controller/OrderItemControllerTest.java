package com.mall.trade.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.trade.dto.OrderItemDTO;
import com.mall.common.page.PageResult;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.trade.service.OrderItemService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrderItemController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class OrderItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderItemService orderItemService;

    @Test
    void pageOrderItems_success() throws Exception {
        final OrderItemDTO orderItemDTO = new OrderItemDTO();
        orderItemDTO.setId(762001L);
        orderItemDTO.setOrderItemNo("ITEM_TEST_WAIT_PAY");
        when(orderItemService.pageOrderItems(any())).thenReturn(PageResult.of(1L, List.of(orderItemDTO)));

        mockMvc.perform(get("/api/trade/order-items")
                        .param("orderId", "761001")
                        .with(user("tester").authorities(() -> "trade:order-item:view")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].orderItemNo").value("ITEM_TEST_WAIT_PAY"));
    }

    @Test
    void pageOrderItems_invalidPageSize_returnParamError() throws Exception {
        mockMvc.perform(get("/api/trade/order-items")
                        .param("pageSize", "201")
                        .with(user("tester").authorities(() -> "trade:order-item:view")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.message").value("pageSize:每页数量不能超过200"));
    }

    @Test
    void reserveAfterSaleQty_internalCommandIsReachable() throws Exception {
        when(orderItemService.reserveAfterSaleQty(900101L, 762001L, 2L)).thenReturn(true);

        mockMvc.perform(post("/api/trade/order-items/762001/aftersale-reservations")
                        .contentType("application/json")
                        .content("{\"afterSaleId\":900101,\"qty\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data").value(true));
    }

    @Test
    void recordRefundSuccess_internalCommandIsReachable() throws Exception {
        when(orderItemService.recordRefundSuccess(900101L, 762001L, 2L, "RF_ORDER_ITEM_1"))
                .thenReturn(true);

        mockMvc.perform(post("/api/trade/order-items/762001/refund-success")
                        .contentType("application/json")
                        .content("{\"afterSaleId\":900101,\"refundQty\":2,\"refundNo\":\"RF_ORDER_ITEM_1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data").value(true));
    }
}
