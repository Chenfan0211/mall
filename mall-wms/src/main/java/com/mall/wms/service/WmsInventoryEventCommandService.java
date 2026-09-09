package com.mall.wms.service;

import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.api.wms.vo.InventoryLockCommandVO;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.util.StringUtils;

/** 在同一 WMS 本地事务内执行库存命令并记录结果事件。 */
@Service
public class WmsInventoryEventCommandService {
    public record InventoryLockEventItem(Long periodId, Long skuId, Long quantity) { }

    private final WmsInventoryService inventoryService;
    private final OutboxPublisher outboxPublisher;

    public WmsInventoryEventCommandService(final WmsInventoryService inventoryService,
            final OutboxPublisher outboxPublisher) {
        this.inventoryService = inventoryService;
        this.outboxPublisher = outboxPublisher;
    }

    @Transactional
    public void lock(final String orderNo, final String idempotentKey,
            final List<InventoryLockEventItem> items) {
        require(orderNo, idempotentKey);
        final List<InventoryLockEventItem> safeItems = requireItems(items);
        final Map<Long, Long> quantities = new LinkedHashMap<>();
        try {
            for (final InventoryLockEventItem item : safeItems) {
                quantities.merge(item.skuId(), item.quantity(), Math::addExact);
            }
        } catch (ArithmeticException overflow) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "库存锁定数量溢出");
        }
        final List<InventoryLockCommandVO> commands = new ArrayList<>();
        quantities.forEach((skuId, quantity) -> {
            final InventoryLockCommandVO command = new InventoryLockCommandVO();
            command.setSkuId(skuId);
            command.setQuantity(quantity);
            commands.add(command);
        });
        inventoryService.lock(orderNo, commands);
        publish("INVENTORY_LOCKED", orderNo, idempotentKey, safeItems, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void publishLockFailed(final String orderNo, final String idempotentKey,
            final List<InventoryLockEventItem> items, final String reason) {
        require(orderNo, idempotentKey);
        if (!StringUtils.hasText(reason)) {
            throw new IllegalArgumentException("库存失败事件缺少原因");
        }
        publish("INVENTORY_LOCK_FAILED", orderNo, idempotentKey, requireItems(items), reason);
    }

    @Transactional
    public void release(final String orderNo, final String idempotentKey,
            final List<InventoryLockEventItem> items) {
        require(orderNo, idempotentKey);
        final List<InventoryLockEventItem> safeItems = requireItems(items);
        inventoryService.release(orderNo);
        publish("INVENTORY_RELEASED", orderNo, idempotentKey, safeItems, null);
    }

    @Transactional
    public void confirmSold(final String orderNo, final String idempotentKey,
            final List<InventoryLockEventItem> items) {
        require(orderNo, idempotentKey);
        final List<InventoryLockEventItem> safeItems = requireItems(items);
        inventoryService.confirmSold(orderNo);
        publish("INVENTORY_SOLD", orderNo, idempotentKey, safeItems, null);
    }

    private void publish(final String eventType, final String orderNo, final String idempotentKey,
            final List<InventoryLockEventItem> items, final String reason) {
        final Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderNo", orderNo);
        payload.put("idempotentKey", idempotentKey);
        payload.put("items", items);
        if (reason != null) {
            payload.put("reason", reason.length() <= 500 ? reason : reason.substring(0, 500));
        }
        outboxPublisher.enqueue(new EventEnvelope(eventType + "-" + orderNo, null, orderNo,
                eventType, 1, LocalDateTime.now(),
                payload));
    }

    private void require(final String orderNo, final String idempotentKey) {
        if (!StringUtils.hasText(orderNo) || !StringUtils.hasText(idempotentKey)) {
            throw new IllegalArgumentException("库存事件缺少订单号或幂等键");
        }
    }

    private List<InventoryLockEventItem> requireItems(final List<InventoryLockEventItem> items) {
        if (items == null || items.isEmpty() || items.stream().anyMatch(item -> item == null
                || item.periodId() == null || item.periodId() <= 0L
                || item.skuId() == null || item.skuId() <= 0L
                || item.quantity() == null || item.quantity() <= 0L)) {
            throw new IllegalArgumentException("库存事件缺少有效明细");
        }
        return List.copyOf(items);
    }
}
