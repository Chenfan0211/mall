package com.mall.trade.service;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.trade.entity.OrdOrderItem;
import com.mall.trade.mapper.OrdOrderItemMapper;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 将 WMS 生成的配送站稳定绑定回订单商品行，核销只认该持久化关系。 */
@Service
public class OrderDeliveryBindingService {
    private final OrdOrderItemMapper orderItemMapper;

    public OrderDeliveryBindingService(final OrdOrderItemMapper orderItemMapper) {
        this.orderItemMapper = orderItemMapper;
    }

    @Transactional
    public void bind(final List<Binding> bindings) {
        if (bindings == null || bindings.isEmpty()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "配送绑定不能为空");
        }
        final Set<Long> itemIds = new HashSet<>();
        final Set<Long> stationRecordIds = new HashSet<>();
        for (final Binding binding : bindings) {
            if (!valid(binding) || !itemIds.add(binding.orderItemId())
                    || !stationRecordIds.add(binding.deliveryStationId())) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "配送绑定数据非法或重复");
            }
        }
        validateCurrent(bindings, orderItemMapper.selectBatchIds(itemIds));
        orderItemMapper.bindDeliveryStations(bindings, LocalDateTime.now());
        validateCurrent(bindings, orderItemMapper.selectBatchIds(itemIds));
    }

    private static boolean valid(final Binding binding) {
        return binding != null && positive(binding.orderId()) && positive(binding.orderItemId())
                && positive(binding.stationId()) && positive(binding.skuId())
                && positive(binding.deliveryStationId());
    }

    private static boolean positive(final Long value) {
        return value != null && value > 0L;
    }

    private static void validateCurrent(final List<Binding> bindings, final List<OrdOrderItem> currentItems) {
        final Map<Long, OrdOrderItem> byId = new HashMap<>();
        if (currentItems != null) currentItems.forEach(item -> byId.put(item.getId(), item));
        if (byId.size() != bindings.size()) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "配送绑定包含不存在的订单商品行");
        }
        for (final Binding binding : bindings) {
            final OrdOrderItem item = byId.get(binding.orderItemId());
            if (item == null || !binding.orderId().equals(item.getOrderId())
                    || !binding.stationId().equals(item.getStationId())
                    || !binding.skuId().equals(item.getSkuId())
                    || (item.getDeliveryStationId() != null
                    && !binding.deliveryStationId().equals(item.getDeliveryStationId()))) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "订单商品行与配送批次不匹配");
            }
        }
    }

    public record Binding(Long orderId, Long orderItemId, Long stationId, Long skuId,
            Long deliveryStationId) { }
}
