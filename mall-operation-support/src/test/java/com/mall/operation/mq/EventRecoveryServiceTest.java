package com.mall.operation.mq;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecord;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxEvent;
import com.mall.common.event.OutboxEventMapper;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

class EventRecoveryServiceTest {

    private final OutboxEventMapper outboxMapper = mock(OutboxEventMapper.class);
    private final EventConsumeRecordMapper consumeMapper = mock(EventConsumeRecordMapper.class);
    private final EventRecoveryAuditMapper auditMapper = mock(EventRecoveryAuditMapper.class);
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @BeforeEach
    void setUp() {
        when(auditMapper.insert(any(EventRecoveryAudit.class))).thenReturn(1);
    }

    @Test
    void recoverOutbox_whenEventIsNotDeadLetter_rejectsAndAuditsWithoutMutation() {
        final OutboxEvent event = outbox(1L, "PUBLISHED");
        when(outboxMapper.selectById(1L)).thenReturn(event);
        final EventRecoveryService service = serviceWithHandler(ignored -> { });

        final EventRecoveryService.RecoveryResult result =
                service.recoverOutbox(1L, "生产故障恢复演练", 9001L, "ops-admin");

        assertFalse(result.success());
        assertEquals("PUBLISHED", result.beforeStatus());
        assertEquals("PUBLISHED", result.afterStatus());
        verify(outboxMapper, never()).recoverDeadLetter(any(), eq(1L), any(LocalDateTime.class));
        assertAudit("OUTBOX", "REJECTED", "PUBLISHED", "PUBLISHED", 9001L,
                "生产故障恢复演练");
    }

    @Test
    void recoverOutbox_whenEventIsDeadLetter_onlyCasToPendingAndAuditsSuccess() {
        final OutboxEvent event = outbox(2L, "DEAD_LETTER");
        when(outboxMapper.selectById(2L)).thenReturn(event);
        event.setProducerService("mall-trade");
        when(outboxMapper.recoverDeadLetter(eq("mall-trade"), eq(2L), any(LocalDateTime.class))).thenReturn(1);
        final EventRecoveryService service = serviceWithHandler(ignored -> { });

        final EventRecoveryService.RecoveryResult result =
                service.recoverOutbox(2L, "MQ 已恢复", 9002L, "ops-admin");

        assertTrue(result.success());
        assertEquals("DEAD_LETTER", result.beforeStatus());
        assertEquals("PENDING", result.afterStatus());
        verify(outboxMapper).recoverDeadLetter(eq("mall-trade"), eq(2L), any(LocalDateTime.class));
        assertAudit("OUTBOX", "SUCCESS", "DEAD_LETTER", "PENDING", 9002L, "MQ 已恢复");
    }

    @Test
    void recoverConsume_dispatchesPersistedEnvelopeThroughDomainBoundary() throws Exception {
        final AtomicInteger handled = new AtomicInteger();
        final EventConsumeRecord record = consumeRecord(3L, "DEAD_LETTER");
        record.setPayloadJson(envelopeJson());
        when(consumeMapper.selectById(3L)).thenReturn(record);
        when(consumeMapper.claimRecovery(eq(3L), any(), any(LocalDateTime.class),
                any(LocalDateTime.class))).thenReturn(1);
        when(consumeMapper.markRecoverySuccess(eq(3L), any(), any(LocalDateTime.class))).thenReturn(1);
        final EventRecoveryService service = serviceWithHandler(event -> {
            assertEquals("REFUND_SUCCESS", event.getEventType());
            handled.incrementAndGet();
        });

        final EventRecoveryService.RecoveryResult result =
                service.recoverConsume(3L, "下游服务恢复", 9003L, "ops-admin");

        assertTrue(result.success());
        assertEquals(1, handled.get());
        assertEquals("SUCCESS", result.afterStatus());
        verify(consumeMapper).markRecoverySuccess(eq(3L), any(), any(LocalDateTime.class));
        assertAudit("CONSUME", "SUCCESS", "DEAD_LETTER", "SUCCESS", 9003L, "下游服务恢复");
    }

    @Test
    void recoverConsume_whenDispatchFails_restoresDeadLetterAndAuditsFailure() throws Exception {
        final EventConsumeRecord record = consumeRecord(4L, "DEAD_LETTER");
        record.setPayloadJson(envelopeJson());
        when(consumeMapper.selectById(4L)).thenReturn(record);
        when(consumeMapper.claimRecovery(eq(4L), any(), any(LocalDateTime.class),
                any(LocalDateTime.class))).thenReturn(1);
        when(consumeMapper.restoreDeadLetter(eq(4L), any(), eq("trade unavailable"),
                any(LocalDateTime.class))).thenReturn(1);
        final EventRecoveryService service = serviceWithHandler(ignored -> {
            throw new IllegalStateException("trade unavailable");
        });

        final EventRecoveryService.RecoveryResult result =
                service.recoverConsume(4L, "原领域重试", 9004L, "ops-admin");

        assertFalse(result.success());
        assertEquals("DEAD_LETTER", result.afterStatus());
        verify(consumeMapper).restoreDeadLetter(eq(4L), any(), eq("trade unavailable"),
                any(LocalDateTime.class));
        assertAudit("CONSUME", "FAILED", "DEAD_LETTER", "DEAD_LETTER", 9004L, "原领域重试");
    }

    @Test
    void recoverConsume_whenPreviousRecoveryLeaseExpired_reclaimsAndDispatches() throws Exception {
        final EventConsumeRecord record = consumeRecord(5L, "PROCESSING");
        record.setLeaseOwner("crashed-recovery");
        record.setLeaseUntil(LocalDateTime.now().minusSeconds(1));
        record.setPayloadJson(envelopeJson());
        when(consumeMapper.selectById(5L)).thenReturn(record);
        when(consumeMapper.claimRecovery(eq(5L), any(), any(LocalDateTime.class),
                any(LocalDateTime.class))).thenReturn(1);
        when(consumeMapper.markRecoverySuccess(eq(5L), any(), any(LocalDateTime.class))).thenReturn(1);
        final AtomicInteger handled = new AtomicInteger();
        final EventRecoveryService service = serviceWithHandler(ignored -> handled.incrementAndGet());

        final EventRecoveryService.RecoveryResult result =
                service.recoverConsume(5L, "恢复进程重启", 9005L, "ops-admin");

        assertTrue(result.success());
        assertEquals(1, handled.get());
        assertEquals("PROCESSING", result.beforeStatus());
        assertEquals("SUCCESS", result.afterStatus());
    }

    @Test
    void recoverConsume_whenPreviousRecoveryLeaseActive_rejectsWithoutDispatch() throws Exception {
        final EventConsumeRecord record = consumeRecord(6L, "PROCESSING");
        record.setLeaseOwner("active-recovery");
        record.setLeaseUntil(LocalDateTime.now().plusMinutes(1));
        record.setPayloadJson(envelopeJson());
        when(consumeMapper.selectById(6L)).thenReturn(record);
        final AtomicInteger handled = new AtomicInteger();
        final EventRecoveryService service = serviceWithHandler(ignored -> handled.incrementAndGet());

        final EventRecoveryService.RecoveryResult result =
                service.recoverConsume(6L, "重复点击", 9006L, "ops-admin");

        assertFalse(result.success());
        assertEquals(0, handled.get());
        verify(consumeMapper, never()).claimRecovery(any(), any(), any(), any());
    }

    private EventRecoveryService serviceWithHandler(final RecordingHandler handler) {
        @SuppressWarnings("unchecked")
        final ObjectProvider<CoreEventHandler> handlers = mock(ObjectProvider.class);
        when(handlers.orderedStream()).thenReturn(Stream.of(handler));
        return new EventRecoveryService(outboxMapper, consumeMapper, auditMapper,
                new CoreEventDispatchService(handlers), objectMapper);
    }

    private void assertAudit(final String recoveryType, final String result,
            final String beforeStatus, final String afterStatus, final Long operatorId,
            final String reason) {
        final ArgumentCaptor<EventRecoveryAudit> captor = ArgumentCaptor.forClass(EventRecoveryAudit.class);
        verify(auditMapper).insert(captor.capture());
        final EventRecoveryAudit audit = captor.getValue();
        assertEquals(recoveryType, audit.getRecoveryType());
        assertEquals(result, audit.getResult());
        assertEquals(beforeStatus, audit.getBeforeStatus());
        assertEquals(afterStatus, audit.getAfterStatus());
        assertEquals(operatorId, audit.getOperatorId());
        assertEquals(reason, audit.getReason());
        assertEquals("RF-1001", audit.getBizKey());
        assertEquals("REFUND_SUCCESS", audit.getEventType());
        assertEquals(1, audit.getEventVersion());
    }

    private static OutboxEvent outbox(final Long id, final String status) {
        final OutboxEvent event = new OutboxEvent();
        event.setId(id);
        event.setMsgId("msg-1001");
        event.setBizKey("RF-1001");
        event.setEventType("REFUND_SUCCESS");
        event.setEventVersion(1);
        event.setStatus(status);
        event.setProducerService("mall-trade");
        return event;
    }

    private static EventConsumeRecord consumeRecord(final Long id, final String status) {
        final EventConsumeRecord record = new EventConsumeRecord();
        record.setId(id);
        record.setConsumerGroup("mall_trade_group");
        record.setMsgId("msg-1001");
        record.setBizKey("RF-1001");
        record.setEventType("REFUND_SUCCESS");
        record.setEventVersion(1);
        record.setStatus(status);
        return record;
    }

    private String envelopeJson() throws Exception {
        return objectMapper.writeValueAsString(new EventEnvelope(
                "msg-1001", "trace-1001", "RF-1001", "REFUND_SUCCESS", 1,
                LocalDateTime.of(2026, 8, 30, 10, 0),
                objectMapper.readTree("{\"refundNo\":\"RF-1001\",\"refundQty\":2}")));
    }

    @FunctionalInterface
    private interface RecordingHandler extends CoreEventHandler {
        @Override
        default boolean supports(final String eventType) {
            return "REFUND_SUCCESS".equals(eventType);
        }
    }
}
