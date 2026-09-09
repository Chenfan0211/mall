package com.mall.trade.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.trade.mapper.FulfillmentRequiredQuantity;
import com.mall.trade.mapper.FulfillmentOrderItem;
import com.mall.trade.mapper.OrdOrderItemMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class FulfillmentSnapshotServiceTest {

    @Test
    void createsStableSnapshotFromTradePaidQuantityInsteadOfSaleProjectionQuantity() {
        final OrdOrderItemMapper mapper = Mockito.mock(OrdOrderItemMapper.class);
        final OutboxPublisher outbox = Mockito.mock(OutboxPublisher.class);
        final FulfillmentSnapshotService service = new FulfillmentSnapshotService(mapper, outbox);
        final LocalDateTime cutoffAt = LocalDateTime.of(2026, 9, 2, 18, 0);
        when(mapper.sumFulfillableQuantityByPeriod(755001L, cutoffAt))
                .thenReturn(List.of(new FulfillmentRequiredQuantity(755001L, 751001L, 4L)));
        when(mapper.listFulfillableOrderItemsByPeriod(755001L, cutoffAt))
                .thenReturn(List.of(
                        new FulfillmentOrderItem(761001L, 762001L, 720001L, 751001L, 1L),
                        new FulfillmentOrderItem(761001L, 762002L, 720001L, 751001L, 3L)));
        final FulfillmentSnapshotService.ClosedPeriod closed = new FulfillmentSnapshotService.ClosedPeriod(
                755001L, "PERIOD_1", 2L, 780001L, 1L, 10L,
                LocalDate.of(2026, 9, 3), cutoffAt,
                List.of(new FulfillmentSnapshotService.Sku(
                        756001L, 750001L, 751001L, 770001L, new BigDecimal("3.50"))));

        service.create(closed, "PERIOD_1", 1, "trace-1");

        verify(mapper).sumFulfillableQuantityByPeriod(755001L, cutoffAt);
        final ArgumentCaptor<EventEnvelope> event = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outbox).enqueue(event.capture());
        assertEquals("FULFILLMENT_REQUIRED", event.getValue().getEventType());
        assertEquals("PERIOD_1", event.getValue().getBizKey());
        assertEquals("trace-1", event.getValue().getTraceId());
        assertEquals(1, event.getValue().getEventVersion());
        @SuppressWarnings("unchecked")
        final Map<String, Object> payload = (Map<String, Object>) event.getValue().getPayload();
        @SuppressWarnings("unchecked")
        final List<Map<String, Object>> items = (List<Map<String, Object>>) payload.get("items");
        assertEquals(1, items.size());
        assertEquals("755001:751001", items.get(0).get("itemKey"));
        assertEquals(4L, items.get(0).get("requiredQty"));
        @SuppressWarnings("unchecked")
        final List<Map<String, Object>> orderItems = (List<Map<String, Object>>) payload.get("orderItems");
        assertEquals(2, orderItems.size());
        assertEquals(762001L, orderItems.get(0).get("orderItemId"));
        assertEquals(761001L, orderItems.get(0).get("orderId"));
        assertEquals(720001L, orderItems.get(0).get("stationId"));
        assertEquals(751001L, orderItems.get(0).get("skuId"));
        assertEquals(1L, orderItems.get(0).get("requiredQty"));
    }
}
