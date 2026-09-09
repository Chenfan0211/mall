package com.mall.wms.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.api.wms.dto.InventoryLockResult;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class WmsInventoryEventCommandServiceTest {

    @Test
    void lockAggregatesSkuForInventoryAndPublishesOriginalPeriodRows() {
        final WmsInventoryService inventoryService = Mockito.mock(WmsInventoryService.class);
        final OutboxPublisher outboxPublisher = Mockito.mock(OutboxPublisher.class);
        final WmsInventoryEventCommandService service =
                new WmsInventoryEventCommandService(inventoryService, outboxPublisher);
        when(inventoryService.lock(any(), any())).thenReturn(InventoryLockResult.success("ORD-1", List.of()));
        final List<WmsInventoryEventCommandService.InventoryLockEventItem> items = List.of(
                new WmsInventoryEventCommandService.InventoryLockEventItem(101L, 9L, 2L),
                new WmsInventoryEventCommandService.InventoryLockEventItem(102L, 9L, 3L));

        service.lock("ORD-1", "IDEM-1", items);

        final ArgumentCaptor<List> lockItems = ArgumentCaptor.forClass(List.class);
        verify(inventoryService).lock(org.mockito.ArgumentMatchers.eq("ORD-1"), lockItems.capture());
        assertEquals(1, lockItems.getValue().size());
        final com.mall.api.wms.vo.InventoryLockCommandVO command =
                (com.mall.api.wms.vo.InventoryLockCommandVO) lockItems.getValue().get(0);
        assertEquals(9L, command.getSkuId());
        assertEquals(5L, command.getQuantity());
        final ArgumentCaptor<EventEnvelope> event = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(event.capture());
        assertEquals("INVENTORY_LOCKED", event.getValue().getEventType());
        @SuppressWarnings("unchecked")
        final Map<String, Object> payload = (Map<String, Object>) event.getValue().getPayload();
        assertEquals(items, payload.get("items"));
    }

    @Test
    void publishLockFailedUsesReasonOnlyAndKeepsOriginalPeriodRows() {
        final WmsInventoryService inventoryService = Mockito.mock(WmsInventoryService.class);
        final OutboxPublisher outboxPublisher = Mockito.mock(OutboxPublisher.class);
        final WmsInventoryEventCommandService service =
                new WmsInventoryEventCommandService(inventoryService, outboxPublisher);
        final List<WmsInventoryEventCommandService.InventoryLockEventItem> items = List.of(
                new WmsInventoryEventCommandService.InventoryLockEventItem(101L, 9L, 2L));

        service.publishLockFailed("ORD-1", "IDEM-1", items, "SKU库存不足: 9");

        final ArgumentCaptor<EventEnvelope> event = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(event.capture());
        assertEquals("INVENTORY_LOCK_FAILED", event.getValue().getEventType());
        @SuppressWarnings("unchecked")
        final Map<String, Object> payload = (Map<String, Object>) event.getValue().getPayload();
        assertEquals("SKU库存不足: 9", payload.get("reason"));
        assertEquals(items, payload.get("items"));
    }

    @Test
    void releaseAndSoldResultsKeepStableInventoryProjectionItems() {
        final WmsInventoryService inventoryService = Mockito.mock(WmsInventoryService.class);
        final OutboxPublisher outboxPublisher = Mockito.mock(OutboxPublisher.class);
        final WmsInventoryEventCommandService service =
                new WmsInventoryEventCommandService(inventoryService, outboxPublisher);
        final List<WmsInventoryEventCommandService.InventoryLockEventItem> items = List.of(
                new WmsInventoryEventCommandService.InventoryLockEventItem(101L, 9L, 2L));

        service.release("ORD-1", "REL-1", items);
        service.confirmSold("ORD-1", "SOLD-1", items);

        final ArgumentCaptor<EventEnvelope> events = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher, Mockito.times(2)).enqueue(events.capture());
        assertEquals(List.of("INVENTORY_RELEASED", "INVENTORY_SOLD"),
                events.getAllValues().stream().map(EventEnvelope::getEventType).toList());
        for (final EventEnvelope event : events.getAllValues()) {
            @SuppressWarnings("unchecked")
            final Map<String, Object> payload = (Map<String, Object>) event.getPayload();
            assertEquals(items, payload.get("items"));
        }
    }
}
