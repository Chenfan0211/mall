package com.mall.wms.mq;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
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
import com.mall.wms.service.WmsFulfillmentGenerationService;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;

class WmsSalePeriodClosedConsumerTest {

    private static final String GROUP = "mall_wms_group_fulfillment_required";
    private static final String VALID_ITEM = "{\"periodSkuId\":756001,\"productId\":750001,"
            + "\"skuId\":751001,\"supplierId\":770001,\"purchasePrice\":3.50,"
            + "\"requiredQty\":4}";
    private static final String SECOND_ITEM = "{\"periodSkuId\":756002,\"productId\":750002,"
            + "\"skuId\":751002,\"supplierId\":770002,\"purchasePrice\":2.00,"
            + "\"requiredQty\":2}";
    private static final String ORDER_ITEMS = "\"orderItems\":["
            + "{\"orderId\":761001,\"orderItemId\":762001,\"stationId\":720001,"
            + "\"skuId\":751001,\"requiredQty\":4},"
            + "{\"orderId\":761001,\"orderItemId\":762002,\"stationId\":720001,"
            + "\"skuId\":751002,\"requiredQty\":2}]";

    @Test
    void warehouseStockDuplicateDeliveryGeneratesFulfillmentOnceWithExactIdempotencyKey() {
        final WmsFulfillmentGenerationService service = Mockito.mock(WmsFulfillmentGenerationService.class);
        final StoreFixture store = new StoreFixture();
        final WmsSalePeriodClosedConsumer consumer = consumer(service, store);

        consumer.onMessage(message(1L, "PERIOD_1", 1, validItems()));
        consumer.onMessage(message(1L, "PERIOD_1", 1, validItems()));

        final ArgumentCaptor<WmsFulfillmentGenerationService.Command> command =
                ArgumentCaptor.forClass(WmsFulfillmentGenerationService.Command.class);
        verify(service, times(1)).generate(command.capture(), eq("PERIOD_1"));
        assertEquals(755001L, command.getValue().periodId());
        assertEquals("PERIOD_1", command.getValue().periodNo());
        assertEquals(1L, command.getValue().stockMode());
        assertEquals(780001L, command.getValue().warehouseId());
        assertEquals(LocalDate.of(2026, 9, 3), command.getValue().deliveryDate());
        assertEquals(6L, command.getValue().requiredQty());
        assertEquals(2, command.getValue().orderItems().size());
        assertEquals(762001L, command.getValue().orderItems().get(0).orderItemId());
        assertEquals(720001L, command.getValue().orderItems().get(0).stationId());
        verify(store.mapper, atLeastOnce()).find(GROUP, "FULFILLMENT_REQUIRED", "PERIOD_1", 1);
        verify(store.mapper).claimAvailable(eq(GROUP), eq("FULFILLMENT_REQUIRED"), eq("PERIOD_1"), eq(1),
                any(), any(), any());
    }

    @Test
    void sameBizKeyDifferentVersionAndDifferentBizKeyAreIndependentDeliveries() {
        final WmsFulfillmentGenerationService service = Mockito.mock(WmsFulfillmentGenerationService.class);
        final StoreFixture store = new StoreFixture();
        final WmsSalePeriodClosedConsumer consumer = consumer(service, store);

        consumer.onMessage(message(1L, "PERIOD_1", 1, validItems()));
        consumer.onMessage(message(1L, "PERIOD_1", 2, validItems()));
        consumer.onMessage(message(1L, "PERIOD_2", 1, validItems()));

        verify(service, times(3)).generate(any(), any());
        assertEquals("SUCCESS", store.record(GROUP, "PERIOD_1", 1).getStatus());
        assertEquals("SUCCESS", store.record(GROUP, "PERIOD_1", 2).getStatus());
        assertEquals("SUCCESS", store.record(GROUP, "PERIOD_2", 1).getStatus());
        assertEquals(3, store.records.size());
        verify(store.mapper, atLeastOnce()).find(GROUP, "FULFILLMENT_REQUIRED", "PERIOD_1", 2);
        verify(store.mapper, atLeastOnce()).find(GROUP, "FULFILLMENT_REQUIRED", "PERIOD_2", 1);
    }

    @Test
    void virtualStockDoesNotInvokeWmsFulfillmentDomain() {
        final WmsFulfillmentGenerationService service = Mockito.mock(WmsFulfillmentGenerationService.class);
        final WmsSalePeriodClosedConsumer consumer = consumer(service, new StoreFixture());

        consumer.onMessage(message(2L, "PERIOD_1", 1, validItems()));

        verify(service, never()).generate(any(), any());
    }

    @Test
    void emptyPaidOrderSnapshotIsSuccessfulNoopInsteadOfDeadLetter() {
        final WmsFulfillmentGenerationService service = Mockito.mock(WmsFulfillmentGenerationService.class);
        final StoreFixture store = new StoreFixture();
        final WmsSalePeriodClosedConsumer consumer = consumer(service, store);

        consumer.onMessage(message(1L, "PERIOD_1", 1, "\"items\":[]"));

        final ArgumentCaptor<WmsFulfillmentGenerationService.Command> command =
                ArgumentCaptor.forClass(WmsFulfillmentGenerationService.Command.class);
        verify(service).generate(command.capture(), eq("PERIOD_1"));
        assertEquals(0L, command.getValue().requiredQty());
        assertEquals("SUCCESS", store.record(GROUP, "PERIOD_1", 1).getStatus());
    }

    @Test
    void zeroSalesWarehouseStockGeneratesZeroQuantityFulfillmentAndMarksSuccess() {
        final WmsFulfillmentGenerationService service = Mockito.mock(WmsFulfillmentGenerationService.class);
        final StoreFixture store = new StoreFixture();
        final WmsSalePeriodClosedConsumer consumer = consumer(service, store);
        final String zeroQuantityItems = items(VALID_ITEM.replace("\"requiredQty\":4", "\"requiredQty\":0"));

        consumer.onMessage(message(1L, "PERIOD_1", 1, zeroQuantityItems));

        final ArgumentCaptor<WmsFulfillmentGenerationService.Command> command =
                ArgumentCaptor.forClass(WmsFulfillmentGenerationService.Command.class);
        verify(service, times(1)).generate(command.capture(), eq("PERIOD_1"));
        assertEquals(0L, command.getValue().requiredQty());
        assertEquals("SUCCESS", store.record(GROUP, "PERIOD_1", 1).getStatus());
    }

    @Test
    void malformedEnvelopePayloadIsRejectedBeforeWmsFulfillmentDomain() {
        final WmsFulfillmentGenerationService service = Mockito.mock(WmsFulfillmentGenerationService.class);
        final StoreFixture store = new StoreFixture();
        final WmsSalePeriodClosedConsumer consumer = consumer(service, store);
        final String malformed = message(1L, "PERIOD_1", 1, validItems())
                .replace("\"deliveryDate\":\"2026-09-03\"", "\"unused\":true");

        assertThrows(IllegalArgumentException.class, () -> consumer.onMessage(malformed));

        verify(service, never()).generate(any(), any());
        verify(store.mapper, never()).insert(any(EventConsumeRecord.class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidItems")
    void invalidItemsAreRejectedBeforeCoordinator(String ignoredCase, String itemsField) {
        final WmsFulfillmentGenerationService service = Mockito.mock(WmsFulfillmentGenerationService.class);
        final StoreFixture store = new StoreFixture();
        final WmsSalePeriodClosedConsumer consumer = consumer(service, store);

        assertThrows(IllegalArgumentException.class,
                () -> consumer.onMessage(message(1L, "PERIOD_1", 1, itemsField)));

        verify(service, never()).generate(any(), any());
        verify(store.mapper, never()).insert(any(EventConsumeRecord.class));
    }

    @Test
    void threeConsecutiveDomainFailuresUseCoordinatorMarkDeadLetter() {
        final WmsFulfillmentGenerationService service = Mockito.mock(WmsFulfillmentGenerationService.class);
        final StoreFixture store = new StoreFixture();
        final WmsSalePeriodClosedConsumer consumer = consumer(service, store);
        doThrow(new IllegalStateException("wms database unavailable"))
                .when(service).generate(any(), any());

        assertThrows(IllegalStateException.class,
                () -> consumer.onMessage(message(1L, "PERIOD_1", 1, validItems())));
        assertThrows(IllegalStateException.class,
                () -> consumer.onMessage(message(1L, "PERIOD_1", 1, validItems())));
        consumer.onMessage(message(1L, "PERIOD_1", 1, validItems()));

        final EventConsumeRecord record = store.record(GROUP, "PERIOD_1", 1);
        assertEquals("DEAD_LETTER", record.getStatus());
        assertEquals(3, record.getRetryCount());
        verify(service, times(3)).generate(any(), any());
        final ArgumentCaptor<EventConsumeRecord> deadLetter = ArgumentCaptor.forClass(EventConsumeRecord.class);
        verify(store.mapper).updateById(deadLetter.capture());
        assertEquals("DEAD_LETTER", deadLetter.getValue().getStatus());
        assertEquals(3, deadLetter.getValue().getRetryCount());
    }

    private static Stream<Arguments> invalidItems() {
        return Stream.of(
                Arguments.of("items 缺失", null),
                Arguments.of("items 非数组", "\"items\":{}"),
                Arguments.of("periodSkuId 缺失", items(VALID_ITEM.replace("\"periodSkuId\":756001,", ""))),
                Arguments.of("periodSkuId 非整数", items(VALID_ITEM.replace("\"periodSkuId\":756001", "\"periodSkuId\":1.5"))),
                Arguments.of("periodSkuId 非正数", items(VALID_ITEM.replace("\"periodSkuId\":756001", "\"periodSkuId\":0"))),
                Arguments.of("requiredQty 缺失", items(VALID_ITEM.replace(",\"requiredQty\":4", ""))),
                Arguments.of("requiredQty 非整数", items(VALID_ITEM.replace("\"requiredQty\":4", "\"requiredQty\":1.5"))),
                Arguments.of("requiredQty 负数", items(VALID_ITEM.replace("\"requiredQty\":4", "\"requiredQty\":-1"))));
    }

    private static WmsSalePeriodClosedConsumer consumer(final WmsFulfillmentGenerationService service,
            final StoreFixture store) {
        @SuppressWarnings("unchecked")
        final ObjectProvider<EventRuntimeMetrics> metrics = Mockito.mock(ObjectProvider.class);
        return new WmsSalePeriodClosedConsumer(new ObjectMapper(), service, store.mapper,
                metrics, "mall_wms_group");
    }

    private static String validItems() {
        return "\"items\":[" + VALID_ITEM + "," + SECOND_ITEM + "]";
    }

    private static String items(final String item) {
        return "\"items\":[" + item + "]";
    }

    private static String message(final long stockMode, final String bizKey, final int version,
            final String itemsField) {
        final String orderItems = itemsField != null
                && (itemsField.equals("\"items\":[]") || itemsField.contains("\"requiredQty\":0"))
                ? "\"orderItems\":[]" : ORDER_ITEMS;
        return "{\"msgId\":\"msg-" + bizKey + "-" + version + "\",\"traceId\":\"trace-1\","
                + "\"eventVersion\":" + version + ",\"eventType\":\"FULFILLMENT_REQUIRED\","
                + "\"bizKey\":\"" + bizKey + "\",\"payload\":{"
                + "\"periodId\":755001,\"periodNo\":\"PERIOD_1\",\"stockMode\":" + stockMode + ","
                + "\"warehouseId\":780001,\"regionId\":1,\"cityId\":10,"
                + "\"deliveryDate\":\"2026-09-03\""
                + (itemsField == null ? "" : "," + itemsField)
                + "," + orderItems + "}}";
    }

    private record EventKey(String group, String eventType, String bizKey, Integer version) { }

    private static final class StoreFixture {
        private final Map<EventKey, EventConsumeRecord> records = new LinkedHashMap<>();
        private final EventConsumeRecordMapper mapper = Mockito.mock(EventConsumeRecordMapper.class);

        private StoreFixture() {
            when(mapper.find(any(), any(), any(), any())).thenAnswer(invocation -> records.get(key(invocation)));
            doAnswer(invocation -> {
                final EventConsumeRecord inserted = invocation.getArgument(0);
                inserted.setId((long) records.size() + 1L);
                records.put(new EventKey(inserted.getConsumerGroup(), inserted.getEventType(),
                        inserted.getBizKey(), inserted.getEventVersion()), inserted);
                return 1;
            }).when(mapper).insert(any(EventConsumeRecord.class));
            when(mapper.claimAvailable(any(), any(), any(), any(), any(), any(), any()))
                    .thenAnswer(invocation -> {
                        final EventConsumeRecord current = records.get(key(invocation));
                        if (current == null || !"RETRY".equals(current.getStatus())) {
                            return 0;
                        }
                        current.setStatus("PROCESSING");
                        current.setLeaseOwner(invocation.getArgument(4));
                        current.setLeaseUntil(invocation.getArgument(5));
                        return 1;
                    });
            when(mapper.markClaimSuccess(any(), any(), any(), any(), any(), any()))
                    .thenAnswer(invocation -> {
                        final EventConsumeRecord current = records.get(key(invocation));
                        current.setStatus("SUCCESS");
                        current.setLeaseOwner(null);
                        current.setLeaseUntil(null);
                        return 1;
                    });
            when(mapper.markClaimFailure(any(), any(), any(), any(), any(), any(), any()))
                    .thenAnswer(invocation -> {
                        final EventConsumeRecord current = records.get(key(invocation));
                        current.setRetryCount(current.getRetryCount() + 1);
                        current.setStatus("RETRY");
                        current.setLastError(invocation.getArgument(5));
                        current.setLeaseOwner(null);
                        current.setLeaseUntil(null);
                        return 1;
                    });
            when(mapper.updateById(any(EventConsumeRecord.class))).thenReturn(1);
        }

        private EventConsumeRecord record(final String group, final String bizKey, final int version) {
            return records.get(new EventKey(group, "FULFILLMENT_REQUIRED", bizKey, version));
        }

        private static EventKey key(final org.mockito.invocation.InvocationOnMock invocation) {
            return new EventKey(invocation.getArgument(0), invocation.getArgument(1),
                    invocation.getArgument(2), invocation.getArgument(3));
        }
    }
}
