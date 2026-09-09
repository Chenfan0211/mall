package com.mall.trade.mq;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecord;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.trade.service.FulfillmentSnapshotService;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;

class SalePeriodClosedFulfillmentConsumerTest {

    @Test
    void duplicateSaleClosedEventCreatesTradeSnapshotOnlyOnce() {
        final FulfillmentSnapshotService service = Mockito.mock(FulfillmentSnapshotService.class);
        final Store store = new Store();
        final SalePeriodClosedFulfillmentConsumer consumer = consumer(service, store);

        consumer.onMessage(message());
        consumer.onMessage(message());

        verify(service, times(1)).create(any(), Mockito.eq("PERIOD_1"), Mockito.eq(1), Mockito.eq("trace-1"));
    }

    @Test
    void threeFailuresEnterDeadLetterWithoutCallingOtherDomains() {
        final FulfillmentSnapshotService service = Mockito.mock(FulfillmentSnapshotService.class);
        final Store store = new Store();
        final SalePeriodClosedFulfillmentConsumer consumer = consumer(service, store);
        doThrow(new IllegalStateException("trade database unavailable"))
                .when(service).create(any(), any(), any(), any());

        assertThrows(IllegalStateException.class, () -> consumer.onMessage(message()));
        assertThrows(IllegalStateException.class, () -> consumer.onMessage(message()));
        consumer.onMessage(message());

        verify(service, times(3)).create(any(), Mockito.eq("PERIOD_1"), Mockito.eq(1), Mockito.eq("trace-1"));
    }

    private static SalePeriodClosedFulfillmentConsumer consumer(
            final FulfillmentSnapshotService service, final Store store) {
        @SuppressWarnings("unchecked")
        final ObjectProvider<EventRuntimeMetrics> metrics = Mockito.mock(ObjectProvider.class);
        return new SalePeriodClosedFulfillmentConsumer(
                new ObjectMapper().findAndRegisterModules(), service, store.mapper, metrics, "mall_trade_group");
    }

    private static String message() {
        return "{\"msgId\":\"msg-1\",\"traceId\":\"trace-1\",\"eventVersion\":1,"
                + "\"eventType\":\"SALE_PERIOD_CLOSED\",\"bizKey\":\"PERIOD_1\",\"payload\":{"
                + "\"periodId\":755001,\"periodNo\":\"PERIOD_1\",\"stockMode\":2,"
                + "\"warehouseId\":780001,\"regionId\":1,\"cityId\":10,"
                + "\"deliveryDate\":\"2026-09-03\",\"cutoffAt\":\"2026-09-02T18:00:00\","
                + "\"items\":[{\"periodSkuId\":756001,\"productId\":750001,"
                + "\"skuId\":751001,\"supplierId\":770001,\"purchasePrice\":3.50}]}}";
    }

    private record Key(String group, String eventType, String bizKey, Integer version) { }

    private static final class Store {
        private final Map<Key, EventConsumeRecord> records = new LinkedHashMap<>();
        private final EventConsumeRecordMapper mapper = Mockito.mock(EventConsumeRecordMapper.class);

        private Store() {
            when(mapper.find(any(), any(), any(), any())).thenAnswer(invocation -> records.get(key(invocation)));
            when(mapper.insert(any(EventConsumeRecord.class))).thenAnswer(invocation -> {
                final EventConsumeRecord row = invocation.getArgument(0);
                row.setId((long) records.size() + 1L);
                records.put(new Key(row.getConsumerGroup(), row.getEventType(), row.getBizKey(),
                        row.getEventVersion()), row);
                return 1;
            });
            when(mapper.claimAvailable(any(), any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
                final EventConsumeRecord row = records.get(key(invocation));
                if (row == null || !"RETRY".equals(row.getStatus())) return 0;
                row.setStatus("PROCESSING");
                row.setLeaseOwner(invocation.getArgument(4));
                return 1;
            });
            when(mapper.markClaimSuccess(any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
                records.get(key(invocation)).setStatus("SUCCESS");
                return 1;
            });
            when(mapper.markClaimFailure(any(), any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
                final EventConsumeRecord row = records.get(key(invocation));
                row.setRetryCount(row.getRetryCount() + 1);
                row.setStatus(row.getRetryCount() >= 3 ? "DEAD_LETTER" : "RETRY");
                return 1;
            });
            when(mapper.updateById(any(EventConsumeRecord.class))).thenReturn(1);
        }

        private static Key key(final org.mockito.invocation.InvocationOnMock invocation) {
            return new Key(invocation.getArgument(0), invocation.getArgument(1),
                    invocation.getArgument(2), invocation.getArgument(3));
        }
    }
}
