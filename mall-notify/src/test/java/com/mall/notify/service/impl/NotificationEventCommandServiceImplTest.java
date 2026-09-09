package com.mall.notify.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.common.event.EventEnvelope;
import com.mall.notify.entity.MsgRecord;
import com.mall.notify.mapper.MsgRecordMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;

class NotificationEventCommandServiceImplTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "ORDER_CREATED",
            "PAYMENT_SUCCESS",
            "ORDER_PAY_TIMEOUT",
            "SALE_PERIOD_CLOSED",
            "OUTBOUND_COMPLETED",
            "AFTERSALE_APPROVED",
            "ORDER_COMPLETED"
    })
    void recordEvent_supportedCoreEvent_persistsInternalAuditMessage(final String eventType) {
        final MsgRecordMapper mapper = Mockito.mock(MsgRecordMapper.class);
        when(mapper.insert(any(MsgRecord.class))).thenReturn(1);
        final NotificationEventCommandServiceImpl service = new NotificationEventCommandServiceImpl(mapper);

        service.recordEvent(event("msg-1", "BIZ-1", eventType, 1));

        final ArgumentCaptor<MsgRecord> captor = ArgumentCaptor.forClass(MsgRecord.class);
        verify(mapper).insert(captor.capture());
        final MsgRecord record = captor.getValue();
        assertNotNull(record.getId());
        assertTrue(record.getMsgNo().matches("[0-9a-f]{64}"));
        assertEquals(0L, record.getReceiverType());
        assertEquals(0L, record.getReceiverId());
        assertEquals(0L, record.getChannelType());
        assertEquals(eventType, record.getBizType());
        assertEquals("BIZ-1", record.getBizNo());
        assertEquals(1L, record.getReadStatus());
        assertEquals(20L, record.getSendStatus());
        assertTrue(record.getTitle().contains(eventType));
        assertTrue(record.getContent().contains("msg-1"));
        assertTrue(record.getContent().contains("BIZ-1"));
    }

    @Test
    void recordEvent_sameBusinessCompositeWithDifferentMessageId_usesSameIdempotencyNumber() {
        final MsgRecordMapper mapper = Mockito.mock(MsgRecordMapper.class);
        when(mapper.insert(any(MsgRecord.class))).thenReturn(1);
        final NotificationEventCommandServiceImpl service = new NotificationEventCommandServiceImpl(mapper);

        service.recordEvent(event("msg-1", "ORD-1", "ORDER_CREATED", 1));
        service.recordEvent(event("msg-2", "ORD-1", "ORDER_CREATED", 1));

        final ArgumentCaptor<MsgRecord> captor = ArgumentCaptor.forClass(MsgRecord.class);
        verify(mapper, Mockito.times(2)).insert(captor.capture());
        final List<MsgRecord> records = captor.getAllValues();
        assertEquals(records.get(0).getMsgNo(), records.get(1).getMsgNo());
        assertNotSame(records.get(0), records.get(1));
    }

    @Test
    void recordEvent_eventTypeOrVersionChanges_changesIdempotencyNumber() {
        final MsgRecordMapper mapper = Mockito.mock(MsgRecordMapper.class);
        when(mapper.insert(any(MsgRecord.class))).thenReturn(1);
        final NotificationEventCommandServiceImpl service = new NotificationEventCommandServiceImpl(mapper);

        service.recordEvent(event("msg-1", "ORD-1", "ORDER_CREATED", 1));
        service.recordEvent(event("msg-1", "ORD-1", "ORDER_CREATED", 2));
        service.recordEvent(event("msg-1", "ORD-1", "ORDER_COMPLETED", 1));

        final ArgumentCaptor<MsgRecord> captor = ArgumentCaptor.forClass(MsgRecord.class);
        verify(mapper, Mockito.times(3)).insert(captor.capture());
        final List<MsgRecord> records = captor.getAllValues();
        assertEquals(3L, records.stream().map(MsgRecord::getMsgNo).distinct().count());
    }

    @Test
    void recordEvent_duplicateMessageNumber_treatsDeliveryAsIdempotentSuccess() {
        final MsgRecordMapper mapper = Mockito.mock(MsgRecordMapper.class);
        when(mapper.insert(any(MsgRecord.class))).thenThrow(new DuplicateKeyException("uk_msg_record_no"));
        final NotificationEventCommandServiceImpl service = new NotificationEventCommandServiceImpl(mapper);

        assertDoesNotThrow(() -> service.recordEvent(event("msg-1", "ORD-1", "ORDER_CREATED", 1)));
    }

    @Test
    void recordEvent_nonDuplicateDatabaseFailure_propagatesOriginalFailure() {
        final MsgRecordMapper mapper = Mockito.mock(MsgRecordMapper.class);
        final DataAccessResourceFailureException failure =
                new DataAccessResourceFailureException("database unavailable");
        when(mapper.insert(any(MsgRecord.class))).thenThrow(failure);
        final NotificationEventCommandServiceImpl service = new NotificationEventCommandServiceImpl(mapper);

        final DataAccessResourceFailureException thrown = assertThrows(DataAccessResourceFailureException.class,
                () -> service.recordEvent(event("msg-1", "ORD-1", "ORDER_CREATED", 1)));

        assertSame(failure, thrown);
    }

    @Test
    void recordEvent_refundSuccess_rejectsFinanceOwnedEvent() {
        final MsgRecordMapper mapper = Mockito.mock(MsgRecordMapper.class);
        final NotificationEventCommandServiceImpl service = new NotificationEventCommandServiceImpl(mapper);

        assertThrows(IllegalArgumentException.class,
                () -> service.recordEvent(event("msg-1", "RF-1", "REFUND_SUCCESS", 1)));

        verify(mapper, never()).insert(any(MsgRecord.class));
    }

    private static EventEnvelope event(
            final String msgId,
            final String bizKey,
            final String eventType,
            final int version) {
        return new EventEnvelope(msgId, "trace-1", bizKey, eventType, version,
                LocalDateTime.of(2026, 8, 30, 9, 0), "{\"source\":\"test\"}");
    }
}
