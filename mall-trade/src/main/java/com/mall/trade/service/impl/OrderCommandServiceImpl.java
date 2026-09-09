package com.mall.trade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.api.trade.dto.OrderDTO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.trade.convert.TradeConvert;
import com.mall.trade.entity.OrdOrder;
import com.mall.trade.entity.OrdOrderStatusLog;
import com.mall.trade.entity.OrdOrderItem;
import com.mall.trade.mapper.OrdOrderMapper;
import com.mall.trade.mapper.OrdOrderItemMapper;
import com.mall.trade.mapper.OrdOrderStatusLogMapper;
import com.mall.trade.service.OrderCommandService;
import com.mall.trade.service.InventorySaleGateway;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class OrderCommandServiceImpl implements OrderCommandService {
    private static final long WAIT_PAY = 10L;
    private static final long PAID = 20L;
    private static final long UNPAID = 10L;
    private static final long PAY_STATUS = 30L;
    private static final long CLOSED = 30L;
    private static final long INVENTORY_SALE_REQUESTED = 60L;
    private static final long INVENTORY_RELEASE_REQUESTED = 70L;
    private final OrdOrderMapper orderMapper;
    private final OrdOrderStatusLogMapper statusLogMapper;
    private final OrdOrderItemMapper orderItemMapper;
    private final TradeConvert tradeConvert;
    private final InventorySaleGateway inventorySaleGateway;
    private final com.mall.trade.service.OrderInventorySagaService inventorySagaService;
    private final OutboxPublisher outboxPublisher;

    public OrderCommandServiceImpl(final OrdOrderMapper orderMapper,
            final OrdOrderStatusLogMapper statusLogMapper, final OrdOrderItemMapper orderItemMapper,
            final TradeConvert tradeConvert,
            final InventorySaleGateway inventorySaleGateway, final OutboxPublisher outboxPublisher,
            final com.mall.trade.service.OrderInventorySagaService inventorySagaService) {
        this.orderMapper = orderMapper;
        this.statusLogMapper = statusLogMapper;
        this.orderItemMapper = orderItemMapper;
        this.tradeConvert = tradeConvert;
        this.inventorySaleGateway = inventorySaleGateway;
        this.outboxPublisher = outboxPublisher;
        this.inventorySagaService = inventorySagaService;
    }

    @Override
    @Transactional
    public OrderDTO markPaid(final String orderNo, final String payNo, final String idempotentKey) {
        if (!StringUtils.hasText(orderNo) || !StringUtils.hasText(payNo) || !StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单号、支付单号和幂等键不能为空");
        }
        final OrdOrder order = orderMapper.selectOne(new LambdaQueryWrapper<OrdOrder>()
                .eq(OrdOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "订单不存在");
        }
        if (Objects.equals(PAID, order.getTradeStatus()) && Objects.equals(PAY_STATUS, order.getPayStatus())) {
            return tradeConvert.toOrderDTO(order);
        }
        if (!Objects.equals(WAIT_PAY, order.getTradeStatus()) || !Objects.equals(UNPAID, order.getPayStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前订单状态不能标记支付成功");
        }
        final LocalDateTime now = LocalDateTime.now();
        final int updated = orderMapper.markPaidIfWaiting(order.getId(), now);
        if (updated != 1) {
            final OrdOrder current = orderMapper.selectById(order.getId());
            if (current != null && Objects.equals(PAID, current.getTradeStatus())
                    && Objects.equals(PAY_STATUS, current.getPayStatus())) {
                return tradeConvert.toOrderDTO(current);
            }
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单状态已被其他请求更新");
        }
        final OrdOrderStatusLog log = new OrdOrderStatusLog();
        log.setId(com.baomidou.mybatisplus.core.toolkit.IdWorker.getId());
        log.setOrderId(order.getId());
        log.setOrderItemId(null);
        log.setStatusLine(1L);
        log.setBeforeStatus(WAIT_PAY);
        log.setAfterStatus(PAID);
        log.setChangeReason("支付成功: " + payNo);
        log.setOperatorType(4L);
        log.setOperatorId(null);
        log.setCreateTime(now);
        log.setUpdateTime(now);
        statusLogMapper.insert(log);
        final Map<String, Object> inventoryPayload = new LinkedHashMap<>();
        inventoryPayload.put("orderNo", order.getOrderNo());
        inventoryPayload.put("orderId", order.getId());
        inventoryPayload.put("userId", order.getUserId());
        inventoryPayload.put("payNo", payNo);
        inventoryPayload.put("idempotentKey", idempotentKey);
        inventoryPayload.put("items", inventoryItems(order.getId()));
        outboxPublisher.enqueue(new EventEnvelope(
                "INV-SALE-" + order.getOrderNo(), null, order.getOrderNo(),
                "INVENTORY_SALE_CONFIRM_REQUESTED", 1, now,
                inventoryPayload));
        order.setTradeStatus(PAID);
        order.setPayStatus(PAY_STATUS);
        order.setPayTime(now);
        order.setInventoryLockStatus(INVENTORY_SALE_REQUESTED);
        return tradeConvert.toOrderDTO(order);
    }

    @Override
    @Transactional
    public OrderDTO timeoutClose(final String orderNo, final String idempotentKey) {
        if (!StringUtils.hasText(orderNo) || !StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单号和幂等键不能为空");
        }
        final OrdOrder order = orderMapper.selectOne(new LambdaQueryWrapper<OrdOrder>()
                .eq(OrdOrder::getOrderNo, orderNo));
        if (order == null) throw new BusinessException(CommonErrorCode.NOT_FOUND, "订单不存在");
        if (Objects.equals(CLOSED, order.getTradeStatus())) return tradeConvert.toOrderDTO(order);
        if (!Objects.equals(WAIT_PAY, order.getTradeStatus()) || !Objects.equals(UNPAID, order.getPayStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前订单状态不能超时关闭");
        }
        final String reason = "系统超时关闭未支付订单";
        if (orderMapper.closeTimeoutIfWaiting(order.getId(), reason) != 1) {
            final OrdOrder current = orderMapper.selectById(order.getId());
            if (current != null && Objects.equals(CLOSED, current.getTradeStatus())) {
                return tradeConvert.toOrderDTO(current);
            }
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单状态已被其他请求更新");
        }
        final LocalDateTime now = LocalDateTime.now();
        final OrdOrderStatusLog log = new OrdOrderStatusLog();
        log.setId(com.baomidou.mybatisplus.core.toolkit.IdWorker.getId());
        log.setOrderId(order.getId());
        log.setStatusLine(1L);
        log.setBeforeStatus(WAIT_PAY);
        log.setAfterStatus(CLOSED);
        log.setChangeReason(reason);
        log.setOperatorType(4L);
        log.setCreateTime(now);
        log.setUpdateTime(now);
        statusLogMapper.insert(log);
        outboxPublisher.enqueue(new EventEnvelope("INV-RELEASE-" + orderNo + "-" + idempotentKey, null, orderNo,
                "INVENTORY_RELEASE_REQUESTED", 1, now,
                inventoryPayload(order, idempotentKey)));
        outboxPublisher.enqueue(new EventEnvelope("ORDER-PAY-TIMEOUT-" + orderNo, null, orderNo,
                "ORDER_PAY_TIMEOUT", 1, now,
                Map.of("orderId", order.getId(), "orderNo", orderNo)));
        order.setTradeStatus(CLOSED);
        order.setInventoryLockStatus(INVENTORY_RELEASE_REQUESTED);
        order.setCancelReason(reason);
        return tradeConvert.toOrderDTO(order);
    }

    @Override
    public OrderDTO retryInventoryRelease(final String orderNo, final String idempotentKey) {
        if (!StringUtils.hasText(orderNo) || !StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单号和幂等键不能为空");
        }
        final OrdOrder order = orderMapper.selectOne(new LambdaQueryWrapper<OrdOrder>()
                .eq(OrdOrder::getOrderNo, orderNo));
        if (order == null) throw new BusinessException(CommonErrorCode.NOT_FOUND, "订单不存在");
        if (Objects.equals(40L, order.getInventoryLockStatus())) {
            return tradeConvert.toOrderDTO(order);
        }
        if (!Objects.equals(50L, order.getInventoryLockStatus())
                && !Objects.equals(INVENTORY_RELEASE_REQUESTED, order.getInventoryLockStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前库存 Saga 状态无需释放补偿");
        }
        ensureRetryAvailable(order);
        try {
            inventorySaleGateway.release(orderNo, 0L, idempotentKey);
        } catch (final RuntimeException exception) {
            recordRetryFailure(orderNo, order.getInventoryLockStatus(), exception);
            throw exception;
        }
        inventorySagaService.markReleased(orderNo);
        order.setInventoryLockStatus(40L);
        order.setInventoryLockRetryCount(0L);
        return tradeConvert.toOrderDTO(order);
    }

    @Override
    public OrderDTO retryInventorySaleConfirmation(final String orderNo, final String idempotentKey) {
        if (!StringUtils.hasText(orderNo) || !StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单号和幂等键不能为空");
        }
        final OrdOrder order = orderMapper.selectOne(new LambdaQueryWrapper<OrdOrder>()
                .eq(OrdOrder::getOrderNo, orderNo));
        if (order == null) throw new BusinessException(CommonErrorCode.NOT_FOUND, "订单不存在");
        if (Objects.equals(30L, order.getInventoryLockStatus())) {
            return tradeConvert.toOrderDTO(order);
        }
        if (!Objects.equals(INVENTORY_SALE_REQUESTED, order.getInventoryLockStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前库存 Saga 状态无需售出确认补偿");
        }
        ensureRetryAvailable(order);
        try {
            inventorySaleGateway.confirmSold(orderNo, 0L, idempotentKey);
        } catch (final RuntimeException exception) {
            recordRetryFailure(orderNo, INVENTORY_SALE_REQUESTED, exception);
            throw exception;
        }
        inventorySagaService.markSold(orderNo);
        order.setInventoryLockStatus(30L);
        order.setInventoryLockRetryCount(0L);
        return tradeConvert.toOrderDTO(order);
    }

    private void ensureRetryAvailable(final OrdOrder order) {
        if (order.getInventoryLockRetryCount() != null && order.getInventoryLockRetryCount() >= 3L) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "库存 Saga 补偿已达上限，请从异常中心恢复");
        }
    }

    private void recordRetryFailure(final String orderNo, final Long status, final RuntimeException exception) {
        final String raw = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
        final String error = raw.length() <= 500 ? raw : raw.substring(0, 500);
        orderMapper.recordInventoryRetryFailure(orderNo, status, error, LocalDateTime.now().plusMinutes(5));
    }

    private Map<String, Object> inventoryPayload(final OrdOrder order, final String idempotentKey) {
        final Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", order.getId());
        payload.put("orderNo", order.getOrderNo());
        payload.put("userId", order.getUserId());
        payload.put("idempotentKey", idempotentKey);
        payload.put("items", inventoryItems(order.getId()));
        return payload;
    }

    private List<Map<String, Object>> inventoryItems(final Long orderId) {
        final List<OrdOrderItem> rows = orderItemMapper.selectList(new LambdaQueryWrapper<OrdOrderItem>()
                .eq(OrdOrderItem::getOrderId, orderId));
        final Map<String, InventoryQuantity> quantities = new LinkedHashMap<>();
        for (final OrdOrderItem row : rows) {
            final String key = row.getPeriodId() + ":" + row.getSkuId();
            quantities.merge(key, new InventoryQuantity(row.getPeriodId(), row.getSkuId(), row.getQty()),
                    (left, right) -> new InventoryQuantity(left.periodId(), left.skuId(),
                            Math.addExact(left.quantity(), right.quantity())));
        }
        if (quantities.isEmpty()) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单缺少库存明细");
        }
        return quantities.values().stream().map(item -> Map.<String, Object>of(
                "periodId", item.periodId(), "skuId", item.skuId(), "quantity", item.quantity())).toList();
    }

    private record InventoryQuantity(Long periodId, Long skuId, Long quantity) { }
}
