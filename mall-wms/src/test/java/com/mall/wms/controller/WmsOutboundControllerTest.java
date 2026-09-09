package com.mall.wms.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.wms.dto.DeliveryOrderDTO;
import com.mall.api.wms.dto.DeliveryStationDTO;
import com.mall.api.wms.dto.WaveBatchDTO;
import com.mall.api.wms.dto.OutboundRecheckDTO;
import com.mall.common.page.PageResult;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.wms.service.WmsOutboundService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(WmsOutboundController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class WmsOutboundControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WmsOutboundService wmsOutboundService;

    @Test
    void pageWaveBatches_success() throws Exception {
        final WaveBatchDTO waveBatchDTO = new WaveBatchDTO();
        waveBatchDTO.setId(784001L);
        waveBatchDTO.setWaveNo("WAVE_TEST_WAIT_LOCK");
        when(wmsOutboundService.pageWaveBatches(any())).thenReturn(PageResult.of(1L, List.of(waveBatchDTO)));

        mockMvc.perform(get("/api/wms/outbound/waves")
                        .param("status", "10")
                        .with(user("tester").authorities(() -> "wms:wave:view")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.list[0].waveNo").value("WAVE_TEST_WAIT_LOCK"));
    }

    @Test
    void getDeliveryOrder_success() throws Exception {
        final DeliveryOrderDTO deliveryOrderDTO = new DeliveryOrderDTO();
        deliveryOrderDTO.setId(786001L);
        deliveryOrderDTO.setDeliveryNo("WMS_DELIVERY_TEST_WAIT");
        when(wmsOutboundService.getDeliveryOrder(786001L)).thenReturn(deliveryOrderDTO);

        mockMvc.perform(get("/api/wms/outbound/deliveries/786001")
                        .with(user("tester").authorities(() -> "wms:delivery:view")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.deliveryNo").value("WMS_DELIVERY_TEST_WAIT"));
    }

    @Test
    void startDelivery_success() throws Exception {
        final DeliveryOrderDTO dto = new DeliveryOrderDTO();
        dto.setId(786001L);
        dto.setStatus(20L);
        when(wmsOutboundService.startDelivery(eq(786001L), any())).thenReturn(dto);

        mockMvc.perform(post("/api/wms/outbound/deliveries/786001/start")
                        .contentType("application/json")
                        .content("{\"idempotentKey\":\"START-786001-1\"}")
                        .with(user("tester").authorities(() -> "wms:delivery:start")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.status").value(20));
    }

    @Test
    void arriveStation_success() throws Exception {
        final DeliveryStationDTO dto = new DeliveryStationDTO();
        dto.setId(786101L);
        dto.setStatus(20L);
        when(wmsOutboundService.arriveStation(eq(786101L), any())).thenReturn(dto);

        mockMvc.perform(post("/api/wms/outbound/delivery-stations/786101/arrive")
                        .contentType("application/json")
                        .content("{\"idempotentKey\":\"ARRIVE-786101-1\"}")
                        .with(user("tester").authorities(() -> "wms:delivery-station:arrive")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.status").value(20));
    }

    @Test
    void completeRecheck_success() throws Exception {
        final OutboundRecheckDTO dto = new OutboundRecheckDTO();
        dto.setId(786201L);
        dto.setStatus(30L);
        when(wmsOutboundService.completeRecheck(eq(786201L), any())).thenReturn(dto);

        mockMvc.perform(post("/api/wms/outbound/rechecks/786201/complete")
                        .contentType("application/json")
                        .content("{\"actualQty\":10,\"idempotentKey\":\"RECHECK-786201-1\"}")
                        .with(user("tester").authorities(() -> "wms:recheck:complete")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.status").value(30));
    }

    @Test
    void pageOutboundRechecks_success() throws Exception {
        final OutboundRecheckDTO dto = new OutboundRecheckDTO();
        dto.setId(786201L);
        dto.setOutboundId(786101L);
        dto.setStatus(10L);
        when(wmsOutboundService.pageOutboundRechecks(any()))
                .thenReturn(PageResult.of(1L, List.of(dto)));

        mockMvc.perform(get("/api/wms/outbound/rechecks")
                        .param("outboundId", "786101")
                        .param("status", "10")
                        .with(user("tester").authorities(() -> "wms:recheck:view")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.list[0].id").value(786201))
                .andExpect(jsonPath("$.data.list[0].outboundId").value(786101));
    }

    @Test
    void getOutboundRecheck_success() throws Exception {
        final OutboundRecheckDTO dto = new OutboundRecheckDTO();
        dto.setId(786201L);
        dto.setOutboundId(786101L);
        when(wmsOutboundService.getOutboundRecheck(786201L)).thenReturn(dto);

        mockMvc.perform(get("/api/wms/outbound/rechecks/786201")
                        .with(user("tester").authorities(() -> "wms:recheck:view")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.id").value(786201));
    }

    @Test
    void pageWaveBatches_invalidPageSize_returnParamError() throws Exception {
        mockMvc.perform(get("/api/wms/outbound/waves")
                        .param("pageSize", "201")
                        .with(user("tester").authorities(() -> "wms:wave:view")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"));
    }
}
