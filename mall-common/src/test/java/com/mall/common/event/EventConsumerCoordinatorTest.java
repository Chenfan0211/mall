package com.mall.common.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class EventConsumerCoordinatorTest {

    @Test
    void consume_firstDelivery_persistsCompleteEnvelopeForAuditedRecovery() throws Exception {
        final AtomicReference<EventConsumeRecord> inserted = new AtomicReference<>();
        final EventConsumeRecordMapper mapper = mock(EventConsumeRecordMapper.class);
        when(mapper.find("mall_test_group", "REFUND_SUCCESS", "RF-1001", 1)).thenReturn(null);
        doAnswer(invocation -> {
            inserted.set(invocation.getArgument(0));
            return 1;
        }).when(mapper).insert(any(EventConsumeRecord.class));
        when(mapper.updateById(any(EventConsumeRecord.class))).thenReturn(1);
        final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
        final EventEnvelope event = new EventEnvelope(
                "msg-1001", "trace-1001", "RF-1001", "REFUND_SUCCESS", 1,
                LocalDateTime.of(2026, 8, 30, 10, 0),
                objectMapper.readTree("{\"refundNo\":\"RF-1001\",\"refundQty\":2}"));
        final EventConsumerCoordinator coordinator = new EventConsumerCoordinator(
                ignored -> { }, mapper, "mall_test_group", EventRuntimeMetrics.noop(), objectMapper);

        assertTrue(coordinator.consume(event));

        final EventEnvelope persisted = objectMapper.readValue(
                inserted.get().getPayloadJson(), EventEnvelope.class);
        assertEquals("msg-1001", persisted.getMsgId());
        assertEquals("RF-1001", persisted.getBizKey());
        assertEquals("REFUND_SUCCESS", persisted.getEventType());
        assertEquals(2, objectMapper.valueToTree(persisted.getPayload()).get("refundQty").asInt());
    }

    @Test
    void consume_existingProcessingRecordWithExpiredLease_reclaimsAndDispatches() {
        final EventEnvelope event = event();
        final EventConsumeRecord record = record("PROCESSING");
        record.setLeaseOwner("crashed-instance");
        record.setLeaseUntil(LocalDateTime.now().minusSeconds(1));
        final EventConsumeRecordMapper mapper = mock(EventConsumeRecordMapper.class);
        when(mapper.find("mall_test_group", "ORDER_CREATED", "ORD-1001", 1)).thenReturn(record);
        when(mapper.claimAvailable(eq("mall_test_group"), eq("ORDER_CREATED"), eq("ORD-1001"), eq(1),
                any(), any(), any())).thenReturn(1);
        when(mapper.markClaimSuccess(eq("mall_test_group"), eq("ORDER_CREATED"), eq("ORD-1001"), eq(1),
                any(), any())).thenReturn(1);
        final AtomicInteger calls = new AtomicInteger();
        final EventConsumerCoordinator coordinator = new EventConsumerCoordinator(
                ignored -> calls.incrementAndGet(), mapper, "mall_test_group", EventRuntimeMetrics.noop());

        assertTrue(coordinator.consume(event));

        assertEquals(1, calls.get());
        verify(mapper).claimAvailable(eq("mall_test_group"), eq("ORDER_CREATED"), eq("ORD-1001"), eq(1),
                any(), any(), any());
    }

    @Test
    void consume_existingProcessingRecordWithActiveLease_doesNotDispatch() {
        final EventEnvelope event = event();
        final EventConsumeRecord record = record("PROCESSING");
        record.setLeaseOwner("active-instance");
        record.setLeaseUntil(LocalDateTime.now().plusMinutes(1));
        final EventConsumeRecordMapper mapper = mock(EventConsumeRecordMapper.class);
        when(mapper.find("mall_test_group", "ORDER_CREATED", "ORD-1001", 1)).thenReturn(record);
        when(mapper.claimAvailable(eq("mall_test_group"), eq("ORDER_CREATED"), eq("ORD-1001"), eq(1),
                any(), any(), any())).thenReturn(0);
        final AtomicInteger calls = new AtomicInteger();
        final EventConsumerCoordinator coordinator = new EventConsumerCoordinator(
                ignored -> calls.incrementAndGet(), mapper, "mall_test_group", EventRuntimeMetrics.noop());

        assertFalse(coordinator.consume(event));

        assertEquals(EventConsumerCoordinator.Status.PROCESSING, coordinator.statusOf(event));
        assertEquals(0, calls.get());
        verify(mapper, never()).markClaimSuccess(any(), any(), any(), any(), any(), any());
    }

    private static EventEnvelope event() {
        return new EventEnvelope("msg-lease", "trace-lease", "ORD-1001", "ORDER_CREATED", 1,
                LocalDateTime.of(2026, 8, 30, 12, 0), "{}");
    }

    private static EventConsumeRecord record(final String status) {
        final EventConsumeRecord record = new EventConsumeRecord();
        record.setId(1001L);
        record.setConsumerGroup("mall_test_group");
        record.setEventType("ORDER_CREATED");
        record.setBizKey("ORD-1001");
        record.setEventVersion(1);
        record.setStatus(status);
        record.setRetryCount(0);
        return record;
    }
}
