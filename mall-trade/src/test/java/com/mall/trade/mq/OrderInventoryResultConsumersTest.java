package com.mall.trade.mq;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecord;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.trade.service.OrderInventorySagaService;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;

class OrderInventoryResultConsumersTest {

    @Test
    void lockedDuplicateDeliveryCreatesOrderOnce() {
        final OrderInventorySagaService service = Mockito.mock(OrderInventorySagaService.class);
        final EventConsumeRecordMapper mapper = statefulMapper(new AtomicReference<>());
        final OrderInventoryResultConsumers.Locked consumer = new OrderInventoryResultConsumers.Locked(
                new ObjectMapper(), service, mapper, metrics(), "mall_trade_group");

        consumer.onMessage(message("INVENTORY_LOCKED", "\"idempotentKey\":\"IDEM-1\""));
        consumer.onMessage(message("INVENTORY_LOCKED", "\"idempotentKey\":\"IDEM-1\""));

        verify(service, times(1)).markLocked("ORD-1");
    }

    @Test
    void failedResultPassesSanitizedReasonToSaga() {
        final OrderInventorySagaService service = Mockito.mock(OrderInventorySagaService.class);
        final OrderInventoryResultConsumers.LockFailed consumer = new OrderInventoryResultConsumers.LockFailed(
                new ObjectMapper(), service, statefulMapper(new AtomicReference<>()), metrics(),
                "mall_trade_group");

        consumer.onMessage(message("INVENTORY_LOCK_FAILED",
                "\"idempotentKey\":\"IDEM-1\",\"reason\":\"SKU库存不足: 9\""));

        verify(service).markLockFailed("ORD-1", "SKU库存不足: 9");
    }

    @SuppressWarnings("unchecked")
    private static ObjectProvider<EventRuntimeMetrics> metrics() {
        return Mockito.mock(ObjectProvider.class);
    }

    private static String message(final String eventType, final String extraPayload) {
        return "{\"msgId\":\"msg-1\",\"eventVersion\":1,\"eventType\":\"" + eventType
                + "\",\"bizKey\":\"ORD-1\",\"payload\":{\"orderNo\":\"ORD-1\","
                + extraPayload + "}}";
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
        when(mapper.claimAvailable(any(), any(), any(), any(), any(), any(), any())).thenReturn(0);
        when(mapper.markClaimSuccess(any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            record.get().setStatus("SUCCESS");
            record.get().setLeaseOwner(null);
            record.get().setLeaseUntil(null);
            return 1;
        });
        return mapper;
    }
}
