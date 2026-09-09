package com.mall.station.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.station.dto.StationWorkbenchDTO;
import com.mall.api.operation.dto.ExceptionRecordDTO;
import com.mall.api.trade.dto.OrderDTO;
import com.mall.api.trade.dto.OrderItemDTO;
import com.mall.api.wms.dto.DeliveryStationDTO;
import com.mall.common.page.PageResult;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.station.service.StationOrderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.Map;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.mockito.ArgumentCaptor;

@WebMvcTest(StationOrderController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@ActiveProfiles("sandbox")
class StationOrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private StationOrderService stationOrderService;

    @Test
    void getWorkbench_success() throws Exception {
        final StationWorkbenchDTO workbenchDTO = new StationWorkbenchDTO();
        workbenchDTO.setStationId(720001L);
        workbenchDTO.setTodayOrderCount(5L);
        workbenchDTO.setAvailableAmount(new BigDecimal("800.0000"));
        when(stationOrderService.getWorkbench(any())).thenReturn(workbenchDTO);

        mockMvc.perform(get("/api/station/workbench/summary")
                        .param("stationId", "720001")
                        .with(user("tester").authorities(() -> "station:workbench:view")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.todayOrderCount").value("5"));
    }

    @Test
    void pageOrders_success() throws Exception {
        final OrderDTO orderDTO = new OrderDTO();
        orderDTO.setId(761005L);
        orderDTO.setOrderNo("ORD_TEST_WAIT_PICKUP");
        when(stationOrderService.pageOrders(any())).thenReturn(PageResult.of(1L, List.of(orderDTO)));

        mockMvc.perform(get("/api/station/workbench/orders")
                        .param("fulfillStatus", "60")
                        .with(user("tester").authorities(() -> "station:order:view")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.list[0].orderNo").value("ORD_TEST_WAIT_PICKUP"));
    }

    @Test
    void pageOrders_invalidPageSize_returnParamError() throws Exception {
        mockMvc.perform(get("/api/station/workbench/orders")
                        .param("pageSize", "201")
                        .with(user("tester").authorities(() -> "station:order:view")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"));
    }

    @Test
    void confirmPickupByOrder_ignoresClientSuppliedOperatorId() throws Exception {
        final OrderItemDTO itemDTO = new OrderItemDTO();
        itemDTO.setId(762005L);
        itemDTO.setFulfillStatus(70L);
        when(stationOrderService.confirmPickup(eq(761005L), eq(762005L), any())).thenReturn(itemDTO);

        mockMvc.perform(post("/api/station/orders/761005/items/762005/pickup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pickedQty\":1,\"operatorId\":999999,\"deliveryStationId\":786102,\"idempotentKey\":\"PICKUP-762005\"}")
                        .with(user("tester").authorities(() -> "station:order:pickup")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.fulfillStatus").value("70"));

        final ArgumentCaptor<com.mall.api.station.vo.StationPickupConfirmVO> request =
                ArgumentCaptor.forClass(com.mall.api.station.vo.StationPickupConfirmVO.class);
        verify(stationOrderService).confirmPickup(eq(761005L), eq(762005L), request.capture());
        final Map<?, ?> boundFields = objectMapper.convertValue(request.getValue(), Map.class);
        assertFalse(boundFields.containsKey("operatorId"), "公开核销请求不得暴露客户端 operatorId");
    }

    @Test
    void legacyPickupRoute_isNotRegisteredInSandbox() throws Exception {
        mockMvc.perform(post("/api/station/workbench/order-items/762005/pickup-confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pickedQty\":1,\"deliveryStationId\":786102,\"idempotentKey\":\"PICKUP-762005\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void workbenchPickupRoute_isNotRegisteredInSandbox() throws Exception {
        mockMvc.perform(post("/api/station/workbench/orders/761005/items/762005/pickup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pickedQty\":1,\"deliveryStationId\":786102,\"idempotentKey\":\"PICKUP-762005\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void confirmPickup_invalidQty_returnParamError() throws Exception {
        mockMvc.perform(post("/api/station/orders/761005/items/762005/pickup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pickedQty\":0,\"deliveryStationId\":786102,\"idempotentKey\":\"PICKUP-762005\"}")
                        .with(user("tester").authorities(() -> "station:order:pickup")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"));
    }

    @Test
    void confirmPickupByOrder_requiresDeliveryStationId() throws Exception {
        mockMvc.perform(post("/api/station/orders/761005/items/762005/pickup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pickedQty\":1,\"operatorId\":700012,\"idempotentKey\":\"PICKUP-762005\"}")
                        .with(user("tester").authorities(() -> "station:order:pickup")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"));
    }

    @Test
    void submitException_success() throws Exception {
        final ExceptionRecordDTO dto = new ExceptionRecordDTO();
        dto.setExceptionNo("EX_TEST");
        dto.setTitle("页面覆盖赣南鲜橙 少件1件");
        when(stationOrderService.submitException(any())).thenReturn(dto);

        mockMvc.perform(post("/api/station/workbench/exceptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderItemId":762005,
                                  "qty":1,
                                  "exceptionType":"SHORTAGE",
                                  "reason":"到货少件",
                                  "idempotentKey":"EX-762005-1"
                                }
                                """)
                        .with(user("tester").authorities(() -> "station:exception:report")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.exceptionNo").value("EX_TEST"));
    }
}
