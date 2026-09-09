package com.mall.wms.controller;

import com.mall.api.wms.dto.WmsDeliveryRouteDTO;
import com.mall.api.wms.dto.WmsTaskDetailDTO;
import com.mall.api.wms.dto.WmsWorkbenchDTO;
import com.mall.common.result.Result;
import com.mall.wms.service.WmsReadModelService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wms/read-model")
public class WmsReadModelController {

    private final WmsReadModelService readModelService;

    public WmsReadModelController(final WmsReadModelService readModelService) {
        this.readModelService = readModelService;
    }

    @GetMapping("/workbench")
    @PreAuthorize("@portalAuthorization.isPortal('warehouse-h5') or hasAuthority('wms:warehouse:view')")
    public Result<WmsWorkbenchDTO> getWorkbench(@RequestParam(required = false) final Long warehouseId) {
        return Result.success(readModelService.getWorkbench(warehouseId));
    }

    @GetMapping("/tasks/{taskType}/{taskId}")
    @PreAuthorize("@portalAuthorization.isPortal('warehouse-h5') or hasAuthority('wms:warehouse:view')")
    public Result<WmsTaskDetailDTO> getTaskDetail(
            @PathVariable final String taskType,
            @PathVariable final Long taskId) {
        return Result.success(readModelService.getTaskDetail(taskType, taskId));
    }

    @GetMapping("/delivery-routes/{deliveryId}")
    @PreAuthorize("@portalAuthorization.isPortal('warehouse-h5') or hasAuthority('wms:delivery:view')")
    public Result<WmsDeliveryRouteDTO> getDeliveryRoute(@PathVariable final Long deliveryId) {
        return Result.success(readModelService.getDeliveryRoute(deliveryId));
    }
}
