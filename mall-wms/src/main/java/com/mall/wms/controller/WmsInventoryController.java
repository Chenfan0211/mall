package com.mall.wms.controller;

import com.mall.api.wms.dto.InventoryDTO;
import com.mall.api.wms.dto.InventoryLockDTO;
import com.mall.api.wms.dto.InventoryLogDTO;
import com.mall.api.wms.dto.StocktakeOrderDTO;
import com.mall.api.wms.dto.InventoryLockResult;
import com.mall.api.wms.vo.InventoryLockRequestVO;
import com.mall.api.wms.vo.WmsCommandVO;
import com.mall.api.wms.vo.WmsInventoryQueryVO;
import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.wms.service.WmsInventoryService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/wms/inventory")
public class WmsInventoryController {

    private final WmsInventoryService wmsInventoryService;

    public WmsInventoryController(final WmsInventoryService wmsInventoryService) {
        this.wmsInventoryService = wmsInventoryService;
    }

    @GetMapping("/stocks")
    @PreAuthorize("@portalAuthorization.isPortal('warehouse-h5') or hasAuthority('wms:inventory:view')")
    public Result<PageResult<InventoryDTO>> pageInventories(@Valid final WmsInventoryQueryVO query) {
        return Result.success(wmsInventoryService.pageInventories(query));
    }

    @GetMapping("/stocks/{id}")
    @PreAuthorize("@portalAuthorization.isPortal('warehouse-h5') or hasAuthority('wms:inventory:view')")
    public Result<InventoryDTO> getInventory(@PathVariable final Long id) {
        return Result.success(wmsInventoryService.getInventory(id));
    }

    @GetMapping("/locks")
    @PreAuthorize("@portalAuthorization.isPortal('warehouse-h5') or hasAuthority('wms:inventory-lock:view')")
    public Result<PageResult<InventoryLockDTO>> pageInventoryLocks(@Valid final WmsInventoryQueryVO query) {
        return Result.success(wmsInventoryService.pageInventoryLocks(query));
    }

    @GetMapping("/locks/{id}")
    @PreAuthorize("@portalAuthorization.isPortal('warehouse-h5') or hasAuthority('wms:inventory-lock:view')")
    public Result<InventoryLockDTO> getInventoryLock(@PathVariable final Long id) {
        return Result.success(wmsInventoryService.getInventoryLock(id));
    }

    @PostMapping("/locks")
    @PreAuthorize("hasAuthority('wms:inventory-lock:create')")
    public Result<InventoryLockResult> lock(@Valid @RequestBody final InventoryLockRequestVO request) {
        return Result.success(wmsInventoryService.lock(request.getBizNo(), request.getItems()));
    }

    @PostMapping("/locks/{bizNo}/release")
    @PreAuthorize("hasAuthority('wms:inventory-lock:release')")
    public Result<Boolean> release(@PathVariable final String bizNo, @Valid @RequestBody final WmsCommandVO command) {
        wmsInventoryService.release(bizNo);
        return Result.success(Boolean.TRUE);
    }

    @PostMapping("/locks/orphans/release")
    @PreAuthorize("hasAuthority('wms:inventory-lock:release')")
    public Result<Boolean> releaseOrphans(@Valid @RequestBody final WmsCommandVO command) {
        wmsInventoryService.releaseOrphanLocks();
        return Result.success(Boolean.TRUE);
    }

    @PostMapping("/locks/{bizNo}/confirm-sold")
    @PreAuthorize("hasAuthority('wms:inventory-lock:confirm-sold')")
    public Result<Boolean> confirmSold(@PathVariable final String bizNo,
            @Valid @RequestBody final WmsCommandVO command) {
        wmsInventoryService.confirmSold(bizNo);
        return Result.success(Boolean.TRUE);
    }

    @GetMapping("/logs")
    @PreAuthorize("@portalAuthorization.isPortal('warehouse-h5') or hasAuthority('wms:inventory-log:view')")
    public Result<PageResult<InventoryLogDTO>> pageInventoryLogs(@Valid final WmsInventoryQueryVO query) {
        return Result.success(wmsInventoryService.pageInventoryLogs(query));
    }

    @GetMapping("/logs/{id}")
    @PreAuthorize("@portalAuthorization.isPortal('warehouse-h5') or hasAuthority('wms:inventory-log:view')")
    public Result<InventoryLogDTO> getInventoryLog(@PathVariable final Long id) {
        return Result.success(wmsInventoryService.getInventoryLog(id));
    }

    @GetMapping("/stocktakes")
    @PreAuthorize("@portalAuthorization.isPortal('warehouse-h5') or hasAuthority('wms:stocktake:view')")
    public Result<PageResult<StocktakeOrderDTO>> pageStocktakeOrders(@Valid final WmsInventoryQueryVO query) {
        return Result.success(wmsInventoryService.pageStocktakeOrders(query));
    }

    @GetMapping("/stocktakes/{id}")
    @PreAuthorize("@portalAuthorization.isPortal('warehouse-h5') or hasAuthority('wms:stocktake:view')")
    public Result<StocktakeOrderDTO> getStocktakeOrder(@PathVariable final Long id) {
        return Result.success(wmsInventoryService.getStocktakeOrder(id));
    }
}
