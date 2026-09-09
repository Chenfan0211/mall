package com.mall.wms.mq;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecord;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.wms.service.WmsInventoryEventCommandService;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;

class InventoryLockRequestedConsumerTest {

    @Test
    void objectPayloadWithSameSkuAcrossPeriodsIsHandledOnceForDuplicateDelivery() {
        final WmsInventoryEventCommandService service = Mockito.mock(WmsInventoryEventCommandService.class);
        final AtomicReference<EventConsumeRecord> record = new AtomicReference<>();
        final InventoryLockRequestedConsumer consumer = consumer(service, statefulMapper(record));

        consumer.onMessage(message(false));
        consumer.onMessage(message(false));

        final ArgumentCaptor<java.util.List<WmsInventoryEventCommandService.InventoryLockEventItem>> items =
                ArgumentCaptor.forClass(java.util.List.class);
        verify(service, times(1)).lock(
                org.mockito.ArgumentMatchers.eq("ORD-1"),
                org.mockito.ArgumentMatchers.eq("IDEM-1"), items.capture());
        assertEquals(java.util.List.of(
                new WmsInventoryEventCommandService.InventoryLockEventItem(101L, 9L, 2L),
                new WmsInventoryEventCommandService.InventoryLockEventItem(102L, 9L, 3L)), items.getValue());
        assertEquals("SUCCESS", record.get().getStatus());
    }

    @Test
    void stringPayloadIsAccepted() {
        final WmsInventoryEventCommandService service = Mockito.mock(WmsInventoryEventCommandService.class);
        final InventoryLockRequestedConsumer consumer = consumer(service, statefulMapper(new AtomicReference<>()));

        consumer.onMessage(message(true));

        verify(service).lock(org.mockito.ArgumentMatchers.eq("ORD-1"),
                org.mockito.ArgumentMatchers.eq("IDEM-1"), any());
    }

    @Test
    void payloadOrderNoDrivesIdempotencyWhenEnvelopeBizKeyDrifts() {
        final WmsInventoryEventCommandService service = Mockito.mock(WmsInventoryEventCommandService.class);
        final Map<String, EventConsumeRecord> records = new ConcurrentHashMap<>();
        final InventoryLockRequestedConsumer consumer = consumer(service, keyedMapper(records));

        consumer.onMessage(message(false).replace("\"bizKey\":\"ORD-1\"", "\"bizKey\":\"WRONG-1\""));
        consumer.onMessage(message(false).replace("\"bizKey\":\"ORD-1\"", "\"bizKey\":\"WRONG-2\""));

        verify(service, times(1)).lock(org.mockito.ArgumentMatchers.eq("ORD-1"),
                org.mockito.ArgumentMatchers.eq("IDEM-1"), any());
        assertEquals(java.util.Set.of("ORD-1"), records.keySet());
    }

    @Test
    void duplicatePeriodAndSkuIsRejectedBeforeCoordinator() {
        final WmsInventoryEventCommandService service = Mockito.mock(WmsInventoryEventCommandService.class);
        final EventConsumeRecordMapper mapper = Mockito.mock(EventConsumeRecordMapper.class);
        final InventoryLockRequestedConsumer consumer = consumer(service, mapper);

        assertThrows(IllegalArgumentException.class,
                () -> consumer.onMessage(message(false).replace("\"periodId\":102", "\"periodId\":101")));

        verify(service, never()).lock(any(), any(), any());
        verify(mapper, never()).insert(any(EventConsumeRecord.class));
    }

    @Test
    void deterministicInventoryFailurePublishesFailedResultAndMarksRequestConsumed() {
        final WmsInventoryEventCommandService service = Mockito.mock(WmsInventoryEventCommandService.class);
        final AtomicReference<EventConsumeRecord> record = new AtomicReference<>();
        final InventoryLockRequestedConsumer consumer = consumer(service, statefulMapper(record));
        doThrow(new BusinessException(CommonErrorCode.CONFLICT, "SKU库存不足: 9"))
                .when(service).lock(any(), any(), any());

        consumer.onMessage(message(false));

        verify(service).publishLockFailed(org.mockito.ArgumentMatchers.eq("ORD-1"),
                org.mockito.ArgumentMatchers.eq("IDEM-1"), any(),
                org.mockito.ArgumentMatchers.eq("SKU库存不足: 9"));
        assertEquals("SUCCESS", record.get().getStatus());
    }

    @Test
    void transientFailureRetriesThreeTimesWithoutPublishingBusinessFailure() {
        final WmsInventoryEventCommandService service = Mockito.mock(WmsInventoryEventCommandService.class);
        final AtomicReference<EventConsumeRecord> record = new AtomicReference<>();
        final InventoryLockRequestedConsumer consumer = consumer(service, statefulMapper(record));
        doThrow(new IllegalStateException("database temporarily unavailable"))
                .when(service).lock(any(), any(), any());

        assertThrows(IllegalStateException.class, () -> consumer.onMessage(message(false)));
        assertThrows(IllegalStateException.class, () -> consumer.onMessage(message(false)));
        consumer.onMessage(message(false));

        verify(service, times(3)).lock(any(), any(), any());
        verify(service, never()).publishLockFailed(any(), any(), any(), any());
        assertEquals("DEAD_LETTER", record.get().getStatus());
    }

    private static InventoryLockRequestedConsumer consumer(final WmsInventoryEventCommandService service,
            final EventConsumeRecordMapper mapper) {
        @SuppressWarnings("unchecked")
        final ObjectProvider<EventRuntimeMetrics> metrics = Mockito.mock(ObjectProvider.class);
        return new InventoryLockRequestedConsumer(new ObjectMapper(), service, mapper, metrics, "mall_wms_group");
    }

    private static String message(final boolean stringPayload) {
        final String payload = "{\"orderId\":1,\"orderNo\":\"ORD-1\",\"userId\":7,"
                + "\"idempotentKey\":\"IDEM-1\",\"items\":["
                + "{\"periodId\":101,\"skuId\":9,\"quantity\":2},"
                + "{\"periodId\":102,\"skuId\":9,\"quantity\":3}]}";
        final String encoded = stringPayload ? "\"" + payload.replace("\"", "\\\"") + "\"" : payload;
        return "{\"msgId\":\"msg-1\",\"traceId\":\"trace-1\",\"eventVersion\":1,"
                + "\"eventType\":\"INVENTORY_LOCK_REQUESTED\",\"bizKey\":\"ORD-1\","
                + "\"payload\":" + encoded + "}";
    }

    private static EventConsumeRecordMapper statefulMapper(final AtomicReference<EventConsumeRecord> record) {
        final EventConsumeRecordMapper mapper = Mockito.mock(EventConsumeRecordMapper.class);
        when(mapper.find(any(), any(), any(), any())).thenAnswer(invocation -> record.get());
        doAnswer(invocation -> {
            final EventConsumeRecord inserted = invocation.getArgument(0);
            inserted.setId(1L);
            record.set(inserted);
            return 1;
        }).when(mapper).insert(any(EventConsumeRecord.class));
        when(mapper.claimAvailable(any(), any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            final EventConsumeRecord current = record.get();
            if (current == null || !"RETRY".equals(current.getStatus())) return 0;
            current.setStatus("PROCESSING");
            current.setLeaseOwner(invocation.getArgument(4));
            current.setLeaseUntil(invocation.getArgument(5));
            return 1;
        });
        when(mapper.markClaimSuccess(any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            record.get().setStatus("SUCCESS");
            record.get().setLeaseOwner(null);
            record.get().setLeaseUntil(null);
            return 1;
        });
        when(mapper.markClaimFailure(any(), any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            final EventConsumeRecord current = record.get();
            current.setRetryCount(current.getRetryCount() + 1);
            current.setStatus("RETRY");
            current.setLeaseOwner(null);
            current.setLeaseUntil(null);
            return 1;
        });
        when(mapper.updateById(any(EventConsumeRecord.class))).thenReturn(1);
        return mapper;
    }

    private static EventConsumeRecordMapper keyedMapper(final Map<String, EventConsumeRecord> records) {
        final EventConsumeRecordMapper mapper = Mockito.mock(EventConsumeRecordMapper.class);
        when(mapper.find(any(), any(), any(), any())).thenAnswer(
                invocation -> records.get(invocation.getArgument(2, String.class)));
        doAnswer(invocation -> {
            final EventConsumeRecord inserted = invocation.getArgument(0);
            inserted.setId(1L);
            records.put(inserted.getBizKey(), inserted);
            return 1;
        }).when(mapper).insert(any(EventConsumeRecord.class));
        when(mapper.claimAvailable(any(), any(), any(), any(), any(), any(), any())).thenReturn(0);
        when(mapper.markClaimSuccess(any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            final EventConsumeRecord current = records.get(invocation.getArgument(2, String.class));
            current.setStatus("SUCCESS");
            current.setLeaseOwner(null);
            current.setLeaseUntil(null);
            return 1;
        });
        return mapper;
    }
}
