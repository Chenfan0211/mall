package com.mall.trade.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.trade.entity.OrdOrder;
import com.mall.trade.mapper.OrdOrderMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class OrderInventorySagaServiceTest {

    @Test
    void lockedTransitionsTenToTwentyAndEnqueuesOrderCreatedOnce() {
        final OrdOrderMapper mapper = Mockito.mock(OrdOrderMapper.class);
        final OutboxPublisher outbox = Mockito.mock(OutboxPublisher.class);
        final OrderInventorySagaService service = new OrderInventorySagaService(mapper, outbox);
        final OrdOrder order = order(20L);
        when(mapper.markInventoryLocked("ORD-1")).thenReturn(1, 0);
        when(mapper.selectOne(any())).thenReturn(order);

        service.markLocked("ORD-1");
        service.markLocked("ORD-1");

        verify(mapper, times(2)).markInventoryLocked("ORD-1");
        final ArgumentCaptor<EventEnvelope> event = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outbox, times(1)).enqueue(event.capture());
        assertEquals("ORDER_CREATED", event.getValue().getEventType());
        @SuppressWarnings("unchecked")
        final java.util.Map<String, Object> payload =
                (java.util.Map<String, Object>) event.getValue().getPayload();
        assertEquals(761001L, payload.get("orderId"));
        assertEquals("ORD-1", payload.get("orderNo"));
        assertEquals(740001L, payload.get("userId"));
    }

    @Test
    void failedTransitionsTenToEightyAndClosesOrderOnlyOnce() {
        final OrdOrderMapper mapper = Mockito.mock(OrdOrderMapper.class);
        final OutboxPublisher outbox = Mockito.mock(OutboxPublisher.class);
        final OrderInventorySagaService service = new OrderInventorySagaService(mapper, outbox);
        when(mapper.markInventoryLockFailed("ORD-1", "SKU库存不足: 9")).thenReturn(1, 0);
        when(mapper.selectOne(any())).thenReturn(order(80L));

        service.markLockFailed("ORD-1", "SKU库存不足: 9");
        service.markLockFailed("ORD-1", "SKU库存不足: 9");

        verify(mapper, times(2)).markInventoryLockFailed("ORD-1", "SKU库存不足: 9");
        verify(outbox, times(0)).enqueue(any());
    }

    private static OrdOrder order(final Long inventoryStatus) {
        final OrdOrder order = new OrdOrder();
        order.setId(761001L);
        order.setOrderNo("ORD-1");
        order.setUserId(740001L);
        order.setPayAmount(new BigDecimal("20.00"));
        order.setInventoryLockStatus(inventoryStatus);
        return order;
    }
}
