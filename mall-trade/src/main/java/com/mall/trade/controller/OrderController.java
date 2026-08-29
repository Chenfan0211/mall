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
import org.springframework.beans.factory.ObjectProvider;

@Validated
@RestController
@RequestMapping("/api/trade/orders")
public class OrderController {

    private final OrderService orderService;
    private final ObjectProvider<com.mall.trade.service.OrderCommandService> orderCommandService;

    public OrderController(final OrderService orderService,
            final ObjectProvider<com.mall.trade.service.OrderCommandService> orderCommandService) {
        this.orderService = orderService;
        this.orderCommandService = orderCommandService;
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

    @PostMapping("/{orderNo}/mark-paid")
    @PreAuthorize("hasAuthority('trade:order:mark-paid')")
    public Result<OrderDTO> markPaid(@PathVariable final String orderNo,
            @RequestBody final Map<String, String> request) {
        final String payNo = request == null ? null : request.get("payNo");
        final String idempotentKey = request == null ? null : request.get("idempotentKey");
        final com.mall.trade.service.OrderCommandService commandService = orderCommandService.getIfAvailable();
        if (commandService == null) {
            throw new com.mall.common.exception.BusinessException(
                    com.mall.common.result.CommonErrorCode.SYSTEM_ERROR, "订单命令服务未启用");
        }
        return Result.success(commandService.markPaid(orderNo, payNo, idempotentKey));
    }
}
