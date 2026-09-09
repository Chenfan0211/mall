package com.mall.supplier.controller;

import com.mall.api.supplier.dto.DeliveryItemDTO;
import com.mall.api.supplier.dto.DeliveryOrderDTO;
import com.mall.api.supplier.vo.DeliveryItemQueryVO;
import com.mall.api.supplier.vo.DeliveryOrderQueryVO;
import com.mall.api.supplier.vo.DeliveryCreateVO;
import com.mall.api.supplier.vo.DeliveryArrivalProofVO;
import com.mall.api.supplier.vo.DeliveryShortageVO;
import com.mall.api.supplier.dto.SupplierCommandResultDTO;
import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.supplier.service.DeliveryService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PutMapping;

@Validated
@RestController
@RequestMapping("/api/supplier/deliveries")
public class DeliveryController {

    private final DeliveryService deliveryService;

    public DeliveryController(final DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @GetMapping
    @PreAuthorize("@portalAuthorization.isPortal('role-workbench-h5') or hasAuthority('delivery:order:view')")
    public Result<PageResult<DeliveryOrderDTO>> pageDeliveryOrders(@Valid final DeliveryOrderQueryVO query) {
        return Result.success(deliveryService.pageDeliveryOrders(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@portalAuthorization.isPortal('role-workbench-h5') or hasAuthority('delivery:order:view')")
    public Result<DeliveryOrderDTO> getDeliveryOrder(@PathVariable final Long id) {
        return Result.success(deliveryService.getDeliveryOrder(id));
    }

    @GetMapping("/items")
    @PreAuthorize("@portalAuthorization.isPortal('role-workbench-h5') or hasAuthority('delivery:item:view')")
    public Result<PageResult<DeliveryItemDTO>> pageDeliveryItems(@Valid final DeliveryItemQueryVO query) {
        return Result.success(deliveryService.pageDeliveryItems(query));
    }

    @GetMapping("/items/{id}")
    @PreAuthorize("@portalAuthorization.isPortal('role-workbench-h5') or hasAuthority('delivery:item:view')")
    public Result<DeliveryItemDTO> getDeliveryItem(@PathVariable final Long id) {
        return Result.success(deliveryService.getDeliveryItem(id));
    }

    @PostMapping
    @PreAuthorize("@portalAuthorization.isPortal('role-workbench-h5')")
    public Result<SupplierCommandResultDTO> createDelivery(@Valid @RequestBody final DeliveryCreateVO command) {
        return Result.success(deliveryService.createDelivery(command));
    }

    @PostMapping("/arrival-proof")
    @PreAuthorize("@portalAuthorization.isPortal('role-workbench-h5')")
    public Result<SupplierCommandResultDTO> submitArrivalProof(@Valid @RequestBody final DeliveryArrivalProofVO command) {
        return Result.success(deliveryService.submitArrivalProof(command));
    }

    /**
     * Canonical command endpoint: the delivery id is part of the resource path,
     * so clients cannot accidentally attach proof to another delivery record.
     */
    @PutMapping("/{id}/arrival-proof")
    @PreAuthorize("@portalAuthorization.isPortal('role-workbench-h5')")
    public Result<SupplierCommandResultDTO> submitArrivalProof(
            @PathVariable final Long id,
            @RequestBody final DeliveryArrivalProofVO command) {
        if (command == null) {
            throw new com.mall.common.exception.BusinessException(
                    com.mall.common.result.CommonErrorCode.PARAM_ERROR, "到仓凭证参数不能为空");
        }
        command.setDeliveryId(id);
        return Result.success(deliveryService.submitArrivalProof(command));
    }

    @PostMapping("/shortage")
    @PreAuthorize("@portalAuthorization.isPortal('role-workbench-h5')")
    public Result<SupplierCommandResultDTO> submitShortage(@Valid @RequestBody final DeliveryShortageVO command) {
        return Result.success(deliveryService.submitShortage(command));
    }

    @PostMapping("/purchases/{purchaseId}/shortages")
    @PreAuthorize("@portalAuthorization.isPortal('role-workbench-h5')")
    public Result<SupplierCommandResultDTO> submitPurchaseShortage(@PathVariable final Long purchaseId, @Valid @RequestBody final DeliveryShortageVO command) {
        command.setPurchaseId(purchaseId);
        return Result.success(deliveryService.submitShortage(command));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("@portalAuthorization.isPortal('role-workbench-h5')")
    public Result<SupplierCommandResultDTO> submitDelivery(@PathVariable final Long id, @RequestBody final java.util.Map<String, String> body) {
        return Result.success(deliveryService.submitDelivery(id, body == null ? null : body.get("idempotentKey")));
    }

}
