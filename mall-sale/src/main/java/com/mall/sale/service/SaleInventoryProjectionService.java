package com.mall.sale.service;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.sale.mapper.SalePublishSkuMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consumes authoritative WMS results into the Sale read model. */
@Service
public class SaleInventoryProjectionService {
    private final SalePublishSkuMapper publishSkuMapper;

    public SaleInventoryProjectionService(final SalePublishSkuMapper publishSkuMapper) {
        this.publishSkuMapper = publishSkuMapper;
    }

    @Transactional
    public void apply(final String eventType, final List<Item> items) {
        final Map<Key, Long> aggregated = aggregate(items);
        for (final Map.Entry<Key, Long> entry : aggregated.entrySet()) {
            final Key key = entry.getKey();
            final Long quantity = entry.getValue();
            final int affected = switch (eventType) {
                case "INVENTORY_LOCKED" -> publishSkuMapper.increaseLocked(key.periodId(), key.skuId(), quantity);
                case "INVENTORY_RELEASED" -> publishSkuMapper.decreaseLocked(key.periodId(), key.skuId(), quantity);
                case "INVENTORY_SOLD" -> publishSkuMapper.moveLockedToSold(key.periodId(), key.skuId(), quantity);
                default -> throw new IllegalArgumentException("不支持的库存投影事件: " + eventType);
            };
            if (affected != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT,
                        "Sale 库存投影与 WMS 结果不一致: periodId=" + key.periodId()
                                + ", skuId=" + key.skuId());
            }
        }
    }

    private static Map<Key, Long> aggregate(final List<Item> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("库存投影事件缺少商品行");
        }
        final Map<Key, Long> aggregated = new LinkedHashMap<>();
        for (final Item item : items) {
            if (item == null || item.periodId() == null || item.periodId() <= 0L
                    || item.skuId() == null || item.skuId() <= 0L
                    || item.quantity() == null || item.quantity() <= 0L) {
                throw new IllegalArgumentException("库存投影商品行字段非法");
            }
            final Key key = new Key(item.periodId(), item.skuId());
            try {
                aggregated.merge(key, item.quantity(), Math::addExact);
            } catch (final ArithmeticException overflow) {
                throw new IllegalArgumentException("库存投影数量溢出", overflow);
            }
        }
        return aggregated;
    }

    public record Item(Long periodId, Long skuId, Long quantity) { }

    private record Key(Long periodId, Long skuId) { }
}
