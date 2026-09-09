package com.mall.trade.controller;

import com.mall.api.trade.dto.OrderDTO;
import com.mall.api.trade.dto.OrderStatusLogDTO;
import com.mall.api.trade.vo.OrderQueryVO;
import com.mall.common.page.PageResult;
import com.mall.common.result.Result;
import com.mall.trade.service.OrderService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.Map;
import com.mall.api.trade.vo.OrderDeliveryConfirmCommandVO;
import com.mall.api.trade.dto.OrderDeliveryConfirmResultDTO;
import com.mall.common.security.CurrentUser;
import com.mall.common.security.DataScopeContext;

@Validated
@RestController
@RequestMapping("/api/trade/orders")
public class OrderController {

    private final OrderService orderService;
    private final com.mall.trade.service.OrderCommandService orderCommandService;
    private final com.mall.trade.service.OrderDeliveryConfirmationService deliveryConfirmationService;

    public OrderController(final OrderService orderService,
            final com.mall.trade.service.OrderCommandService orderCommandService,
            final com.mall.trade.service.OrderDeliveryConfirmationService deliveryConfirmationService) {
        this.orderService = orderService;
        this.orderCommandService = orderCommandService;
        this.deliveryConfirmationService = deliveryConfirmationService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('trade:order:view')")
    public Result<PageResult<OrderDTO>> pageOrders(@Valid final OrderQueryVO query) {
        return Result.success(orderService.pageOrders(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('trade:order:view')")
    public Result<OrderDTO> getOrder(@PathVariable final Long id) {
        return Result.success(orderService.getOrder(id));
    }

    @GetMapping("/{id}/status-logs")
    @PreAuthorize("hasAuthority('trade:order:view')")
    public Result<List<OrderStatusLogDTO>> listStatusLogs(@PathVariable final Long id) {
        return Result.success(orderService.listStatusLogs(id));
    }

    @PostMapping("/delivery-confirm")
    @PreAuthorize("hasAuthority('trade:order:delivery-confirm')")
    public Result<OrderDeliveryConfirmResultDTO> confirmDelivered(
            @Valid @RequestBody final OrderDeliveryConfirmCommandVO request) {
        request.setOperatorContext(trustedContext());
        return Result.success(deliveryConfirmationService.confirmDelivered(request));
    }

    private OrderDeliveryConfirmCommandVO.OperatorContext trustedContext() {
        final OrderDeliveryConfirmCommandVO.OperatorContext context = new OrderDeliveryConfirmCommandVO.OperatorContext();
        context.setOperatorId(CurrentUser.requireAccountId());
        context.setSubjectType(CurrentUser.requireSubjectType());
        context.setSubjectId(CurrentUser.requireId());
        context.setOperatorType(5L);
        final DataScopeContext.DataScope scope = DataScopeContext.get();
        if (scope != null) { context.setStationIds(scope.getStationIds()); context.setAllPlatform(scope.isAllPlatform()); }
        return context;
    }

    @PostMapping("/{orderNo}/mark-paid")
    @PreAuthorize("hasAuthority('trade:order:mark-paid')")
    public Result<OrderDTO> markPaid(@PathVariable final String orderNo,
            @RequestBody final Map<String, String> request) {
        final String payNo = request == null ? null : request.get("payNo");
        final String idempotentKey = request == null ? null : request.get("idempotentKey");
        return Result.success(orderCommandService.markPaid(orderNo, payNo, idempotentKey));
    }

    @PostMapping("/{orderNo}/internal/timeout-close")
    @PreAuthorize("hasAuthority('trade:order:timeout-close')")
    public Result<OrderDTO> timeoutClose(@PathVariable final String orderNo,
            @RequestBody final Map<String, String> request) {
        final String idempotentKey = request == null ? null : request.get("idempotentKey");
        return Result.success(orderCommandService.timeoutClose(orderNo, idempotentKey));
    }

    @PostMapping("/{orderNo}/internal/inventory-release/retry")
    @PreAuthorize("hasAuthority('trade:order:inventory-release-retry')")
    public Result<OrderDTO> retryInventoryRelease(@PathVariable final String orderNo,
            @RequestBody final Map<String, String> request) {
        final String idempotentKey = request == null ? null : request.get("idempotentKey");
        return Result.success(orderCommandService.retryInventoryRelease(orderNo, idempotentKey));
    }

    @PostMapping("/{orderNo}/internal/inventory-sale/retry")
    @PreAuthorize("hasAuthority('trade:order:inventory-sale-retry')")
    public Result<OrderDTO> retryInventorySaleConfirmation(@PathVariable final String orderNo,
            @RequestBody final Map<String, String> request) {
        final String idempotentKey = request == null ? null : request.get("idempotentKey");
        return Result.success(orderCommandService.retryInventorySaleConfirmation(orderNo, idempotentKey));
    }
}
