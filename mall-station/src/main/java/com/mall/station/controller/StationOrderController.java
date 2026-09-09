package com.mall.station.controller;

import com.mall.api.operation.dto.ExceptionRecordDTO;
import com.mall.api.station.dto.StationWorkbenchDTO;
import com.mall.api.station.vo.StationDeliveryQueryVO;
import com.mall.api.station.vo.StationExceptionSubmitVO;
import com.mall.api.station.vo.StationOrderQueryVO;
import com.mall.api.station.vo.StationPickupConfirmVO;
import com.mall.api.station.vo.StationWorkbenchQueryVO;
import com.mall.api.trade.dto.OrderDTO;
import com.mall.api.trade.dto.OrderItemDTO;
import com.mall.api.wms.dto.DeliveryOrderDTO;
import com.mall.api.wms.dto.DeliveryStationDTO;
import com.mall.api.wms.dto.ReturnHandoverDTO;
import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.station.service.StationOrderService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

@Validated
@RestController
@RequestMapping("/api/station")
public class StationOrderController {

    private final StationOrderService stationOrderService;

    public StationOrderController(final StationOrderService stationOrderService) {
        this.stationOrderService = stationOrderService;
    }

    @GetMapping("/workbench/summary")
    @PreAuthorize("@stationAuthorization.can('station:workbench:view')")
    public Result<StationWorkbenchDTO> getWorkbench(@Valid final StationWorkbenchQueryVO query) {
        return Result.success(stationOrderService.getWorkbench(query));
    }

    @GetMapping("/workbench/orders")
    @PreAuthorize("@stationAuthorization.can('station:order:view')")
    public Result<PageResult<OrderDTO>> pageOrders(@Valid final StationOrderQueryVO query) {
        return Result.success(stationOrderService.pageOrders(query));
    }

    @GetMapping("/workbench/orders/{id}")
    @PreAuthorize("@stationAuthorization.can('station:order:view')")
    public Result<OrderDTO> getOrder(@PathVariable final Long id) {
        return Result.success(stationOrderService.getOrder(id));
    }

    @GetMapping("/workbench/order-items")
    @PreAuthorize("@stationAuthorization.can('station:order:view')")
    public Result<PageResult<OrderItemDTO>> pageOrderItems(@Valid final StationOrderQueryVO query) {
        return Result.success(stationOrderService.pageOrderItems(query));
    }

    @GetMapping("/workbench/order-items/{id}")
    @PreAuthorize("@stationAuthorization.can('station:order:view')")
    public Result<OrderItemDTO> getOrderItem(@PathVariable final Long id) {
        return Result.success(stationOrderService.getOrderItem(id));
    }

    @PostMapping("/orders/{orderId}/items/{itemId}/pickup")
    @PreAuthorize("@stationAuthorization.can('station:order:pickup')")
    public Result<OrderItemDTO> confirmPickupByOrder(
            @PathVariable final Long orderId,
            @PathVariable final Long itemId,
            @Valid @RequestBody final StationPickupConfirmVO request) {
        return Result.success(stationOrderService.confirmPickup(orderId, itemId, request));
    }

    @GetMapping("/workbench/deliveries")
    @PreAuthorize("@stationAuthorization.can('station:arrival:view')")
    public Result<PageResult<DeliveryOrderDTO>> pageDeliveryOrders(@Valid final StationDeliveryQueryVO query) {
        return Result.success(stationOrderService.pageDeliveryOrders(query));
    }

    @GetMapping("/workbench/deliveries/{id}")
    @PreAuthorize("@stationAuthorization.can('station:arrival:view')")
    public Result<DeliveryOrderDTO> getDeliveryOrder(@PathVariable final Long id) {
        return Result.success(stationOrderService.getDeliveryOrder(id));
    }

    @GetMapping("/workbench/delivery-stations")
    @PreAuthorize("@stationAuthorization.can('station:arrival:view')")
    public Result<PageResult<DeliveryStationDTO>> pageDeliveryStations(@Valid final StationDeliveryQueryVO query) {
        return Result.success(stationOrderService.pageDeliveryStations(query));
    }

    @GetMapping("/workbench/delivery-stations/{id}")
    @PreAuthorize("@stationAuthorization.can('station:arrival:view')")
    public Result<DeliveryStationDTO> getDeliveryStation(@PathVariable final Long id) {
        return Result.success(stationOrderService.getDeliveryStation(id));
    }

    @GetMapping("/workbench/returns")
    @PreAuthorize("@stationAuthorization.can('station:return:view')")
    public Result<PageResult<ReturnHandoverDTO>> pageReturnHandovers(@Valid final StationDeliveryQueryVO query) {
        return Result.success(stationOrderService.pageReturnHandovers(query));
    }

    @GetMapping("/workbench/returns/{id}")
    @PreAuthorize("@stationAuthorization.can('station:return:view')")
    public Result<ReturnHandoverDTO> getReturnHandover(@PathVariable final Long id) {
        return Result.success(stationOrderService.getReturnHandover(id));
    }

    @GetMapping("/workbench/exceptions")
    @PreAuthorize("@stationAuthorization.can('station:exception:view')")
    public Result<PageResult<ExceptionRecordDTO>> pageExceptions(@Valid final StationDeliveryQueryVO query) {
        return Result.success(stationOrderService.pageExceptions(query));
    }

    @PostMapping("/workbench/exceptions")
    @PreAuthorize("@stationAuthorization.can('station:exception:report')")
    public Result<ExceptionRecordDTO> submitException(
            @Valid @RequestBody final StationExceptionSubmitVO request) {
        return Result.success(stationOrderService.submitException(request));
    }
}
