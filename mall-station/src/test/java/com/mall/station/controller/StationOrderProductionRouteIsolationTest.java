package com.mall.station.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.common.web.GlobalExceptionHandler;
import com.mall.station.service.StationOrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(StationOrderController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@ActiveProfiles("prod")
class StationOrderProductionRouteIsolationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StationOrderService stationOrderService;

    @Test
    void legacyPickupRoute_isNotRegisteredInProduction() throws Exception {
        mockMvc.perform(post("/api/station/workbench/order-items/762005/pickup-confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pickedQty\":1,\"deliveryStationId\":786102,\"idempotentKey\":\"PICKUP-762005\"}"))
                .andExpect(status().isNotFound());
    }
}
