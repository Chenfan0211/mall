package com.mall.trade.service;

import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.trade.mapper.FulfillmentRequiredQuantity;
import com.mall.trade.mapper.FulfillmentOrderItem;
import com.mall.trade.mapper.OrdOrderItemMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** 以订单域已支付商品行为事实源，生成截团后的不可变履约需求快照。 */
@Service
public class FulfillmentSnapshotService {
    private static final long WAREHOUSE_STOCK_MODE = 1L;
    private static final long VIRTUAL_STOCK_MODE = 2L;

    private final OrdOrderItemMapper orderItemMapper;
    private final OutboxPublisher outboxPublisher;

    public FulfillmentSnapshotService(final OrdOrderItemMapper orderItemMapper,
            final OutboxPublisher outboxPublisher) {
        this.orderItemMapper = orderItemMapper;
        this.outboxPublisher = outboxPublisher;
    }

    @Transactional
    public void create(final ClosedPeriod closed, final String bizKey, final Integer eventVersion,
            final String traceId) {
        validate(closed, bizKey, eventVersion);
        final Map<Long, Sku> metadataBySku = metadataBySku(closed.items());
        final List<FulfillmentRequiredQuantity> quantities =
                orderItemMapper.sumFulfillableQuantityByPeriod(closed.periodId(), closed.cutoffAt());
        final List<FulfillmentOrderItem> orderItems =
                orderItemMapper.listFulfillableOrderItemsByPeriod(closed.periodId(), closed.cutoffAt());
        final List<Map<String, Object>> items = (quantities == null ? List.<FulfillmentRequiredQuantity>of() : quantities)
                .stream()
                .map(quantity -> snapshotItem(closed.periodId(), metadataBySku, quantity))
                .toList();

        final Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("periodId", closed.periodId());
        payload.put("periodNo", closed.periodNo());
        payload.put("stockMode", closed.stockMode());
        payload.put("warehouseId", closed.warehouseId());
        payload.put("regionId", closed.regionId());
        payload.put("cityId", closed.cityId());
        payload.put("deliveryDate", closed.deliveryDate());
        payload.put("cutoffAt", closed.cutoffAt());
        payload.put("items", items);
        payload.put("orderItems", (orderItems == null ? List.<FulfillmentOrderItem>of() : orderItems).stream()
                .map(FulfillmentSnapshotService::orderItem)
                .toList());
        outboxPublisher.enqueue(new EventEnvelope(
                "FULFILLMENT-REQUIRED-" + closed.periodNo() + "-" + eventVersion,
                traceId, bizKey, "FULFILLMENT_REQUIRED", eventVersion, closed.cutoffAt(), payload));
    }

    private static Map<String, Object> orderItem(final FulfillmentOrderItem source) {
        if (source == null || source.orderId() == null || source.orderId() <= 0L
                || source.orderItemId() == null || source.orderItemId() <= 0L
                || source.stationId() == null || source.stationId() <= 0L
                || source.skuId() == null || source.skuId() <= 0L
                || source.requiredQty() == null || source.requiredQty() <= 0L) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单商品履约明细非法");
        }
        final Map<String, Object> item = new LinkedHashMap<>();
        item.put("orderId", source.orderId());
        item.put("orderItemId", source.orderItemId());
        item.put("stationId", source.stationId());
        item.put("skuId", source.skuId());
        item.put("requiredQty", source.requiredQty());
        return item;
    }

    private static Map<Long, Sku> metadataBySku(final List<Sku> items) {
        final Map<Long, Sku> result = new HashMap<>();
        for (final Sku item : items) {
            if (item == null || item.periodSkuId() == null || item.periodSkuId() <= 0L
                    || item.productId() == null || item.productId() <= 0L
                    || item.skuId() == null || item.skuId() <= 0L
                    || item.supplierId() == null || item.supplierId() <= 0L
                    || item.purchasePrice() == null || item.purchasePrice().compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException(CommonErrorCode.PARAM_ERROR, "截团 SKU 元数据不完整");
            }
            if (result.putIfAbsent(item.skuId(), item) != null) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "截团 SKU 元数据重复");
            }
        }
        return result;
    }

    private static Map<String, Object> snapshotItem(final Long periodId, final Map<Long, Sku> metadataBySku,
            final FulfillmentRequiredQuantity quantity) {
        if (quantity == null || !periodId.equals(quantity.getPeriodId()) || quantity.getSkuId() == null
                || quantity.getRequiredQty() == null || quantity.getRequiredQty() <= 0L) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单履约汇总结果非法");
        }
        final Sku source = metadataBySku.get(quantity.getSkuId());
        if (source == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单 SKU 不在截团快照中");
        }
        final Map<String, Object> item = new LinkedHashMap<>();
        item.put("itemKey", periodId + ":" + source.skuId());
        item.put("periodSkuId", source.periodSkuId());
        item.put("periodId", periodId);
        item.put("productId", source.productId());
        item.put("skuId", source.skuId());
        item.put("supplierId", source.supplierId());
        item.put("purchasePrice", source.purchasePrice());
        item.put("requiredQty", quantity.getRequiredQty());
        return item;
    }

    private static void validate(final ClosedPeriod closed, final String bizKey, final Integer eventVersion) {
        if (closed == null || closed.periodId() == null || closed.periodId() <= 0L
                || !StringUtils.hasText(closed.periodNo()) || !StringUtils.hasText(bizKey)
                || closed.stockMode() == null
                || (closed.stockMode() != WAREHOUSE_STOCK_MODE && closed.stockMode() != VIRTUAL_STOCK_MODE)
                || closed.warehouseId() == null || closed.warehouseId() <= 0L
                || closed.cityId() == null || closed.cityId() <= 0L
                || closed.deliveryDate() == null || closed.cutoffAt() == null
                || closed.items() == null || closed.items().isEmpty()
                || eventVersion == null || eventVersion <= 0) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "截团履约快照参数不完整");
        }
    }

    public record ClosedPeriod(Long periodId, String periodNo, Long stockMode, Long warehouseId,
            Long regionId, Long cityId, LocalDate deliveryDate, LocalDateTime cutoffAt, List<Sku> items) { }

    public record Sku(Long periodSkuId, Long productId, Long skuId, Long supplierId,
            BigDecimal purchasePrice) { }
}
