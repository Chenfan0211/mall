package com.mall.trade.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.common.exception.BusinessException;
import com.mall.trade.entity.OrdOrderItem;
import com.mall.trade.mapper.OrdOrderItemMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class OrderDeliveryBindingServiceTest {

    @Test
    void bindsOnlyWhenOrderStationAndSkuMatchTheStableOrderItem() {
        final OrdOrderItemMapper mapper = Mockito.mock(OrdOrderItemMapper.class);
        final OrderDeliveryBindingService service = new OrderDeliveryBindingService(mapper);
        final OrderDeliveryBindingService.Binding binding =
                new OrderDeliveryBindingService.Binding(761001L, 762001L, 720001L, 751001L, 786101L);
        final OrdOrderItem before = item(null);
        final OrdOrderItem after = item(786101L);
        when(mapper.selectBatchIds(any())).thenReturn(List.of(before), List.of(after));

        service.bind(List.of(binding));

        verify(mapper).bindDeliveryStations(any(), any());
    }

    @Test
    void rejectsCrossStationBindingWithoutUpdatingTheOrderItem() {
        final OrdOrderItemMapper mapper = Mockito.mock(OrdOrderItemMapper.class);
        final OrderDeliveryBindingService service = new OrderDeliveryBindingService(mapper);
        when(mapper.selectBatchIds(any())).thenReturn(List.of(item(null)));

        assertThrows(BusinessException.class, () -> service.bind(List.of(
                new OrderDeliveryBindingService.Binding(761001L, 762001L, 720999L, 751001L, 786101L))));

        verify(mapper, never()).bindDeliveryStations(any(), any());
    }

    private static OrdOrderItem item(final Long deliveryStationId) {
        final OrdOrderItem item = new OrdOrderItem();
        item.setId(762001L);
        item.setOrderId(761001L);
        item.setStationId(720001L);
        item.setSkuId(751001L);
        item.setDeliveryStationId(deliveryStationId);
        return item;
    }
}
