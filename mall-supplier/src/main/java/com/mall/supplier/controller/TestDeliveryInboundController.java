package com.mall.supplier.controller;

import com.mall.api.supplier.vo.DeliveryInboundResultVO;
import com.mall.api.supplier.dto.SupplierCommandResultDTO;
import com.mall.common.result.Result;
import com.mall.supplier.service.DeliveryService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Test fixture endpoint only. Production WMS must publish INBOUND_RECEIVED instead. */
@Profile("test")
@Validated
@RestController
@RequestMapping("/api/supplier/deliveries")
public class TestDeliveryInboundController {

    private final DeliveryService deliveryService;

    public TestDeliveryInboundController(final DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @PostMapping("/{id}/inbound-result")
    @PreAuthorize("hasAuthority('supplier:delivery:inbound-result')")
    public Result<SupplierCommandResultDTO> applyInboundResult(@PathVariable final Long id,
            @Valid @RequestBody final DeliveryInboundResultVO command) {
        command.setDeliveryId(id);
        return Result.success(deliveryService.applyInboundResult(command));
    }
}
