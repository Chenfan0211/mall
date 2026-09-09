package com.mall.wms.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.wms.dto.WmsDeliveryRouteDTO;
import com.mall.api.wms.dto.WmsTaskDetailDTO;
import com.mall.api.wms.dto.WmsWorkbenchDTO;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.wms.service.WmsReadModelService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(WmsReadModelController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class WmsReadModelControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WmsReadModelService readModelService;

    @Test
    void getWorkbench_success() throws Exception {
        final WmsWorkbenchDTO workbench = new WmsWorkbenchDTO();
        workbench.setPendingInbound(3L);
        workbench.setTodos(List.of());
        workbench.setOutboundTrend(List.of());
        when(readModelService.getWorkbench(50001L)).thenReturn(workbench);

        mockMvc.perform(get("/api/wms/read-model/workbench").param("warehouseId", "50001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.pendingInbound").value(3));
    }

    @Test
    void getTaskDetail_success() throws Exception {
        final WmsTaskDetailDTO detail = new WmsTaskDetailDTO();
        detail.setTaskType("PICK");
        detail.setBizNo("PICK_TEST_001");
        detail.setItems(List.of());
        when(readModelService.getTaskDetail("PICK", 784101L)).thenReturn(detail);

        mockMvc.perform(get("/api/wms/read-model/tasks/PICK/784101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.bizNo").value("PICK_TEST_001"));
    }

    @Test
    void getDeliveryRoute_success() throws Exception {
        final WmsDeliveryRouteDTO route = new WmsDeliveryRouteDTO();
        route.setDeliveryNo("DEL_TEST_001");
        route.setLineName("广州一号线");
        route.setStations(List.of());
        route.setItems(List.of());
        when(readModelService.getDeliveryRoute(786001L)).thenReturn(route);

        mockMvc.perform(get("/api/wms/read-model/delivery-routes/786001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.lineName").value("广州一号线"));
    }
}
