package com.mall.finance.mq;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecord;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.finance.service.CommissionService;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class FinanceRefundSuccessConsumerTest {

    @Test
    void consumesRefundSuccessAndDelegatesToCommissionDomain() {
        final CommissionService service = Mockito.mock(CommissionService.class);
        final EventConsumeRecordMapper mapper = statefulMapper(new AtomicReference<>());
        final FinanceRefundSuccessConsumer consumer =
                new FinanceRefundSuccessConsumer(new ObjectMapper(), service, mapper);

        consumer.onMessage(message());
        consumer.onMessage(message());

        verify(service, times(1)).clawbackByOrderItem(9001L, 9002L, 2L,
                new java.math.BigDecimal("20.0000"), "RF_1",
                "RF_1:9002");
    }

    @Test
    void whenDomainHandlerFailsThreeTimes_consumeRecordMovesToDeadLetter() {
        final CommissionService service = Mockito.mock(CommissionService.class);
        final AtomicReference<EventConsumeRecord> record = new AtomicReference<>();
        final EventConsumeRecordMapper mapper = statefulMapper(record);
        final FinanceRefundSuccessConsumer consumer =
                new FinanceRefundSuccessConsumer(new ObjectMapper(), service, mapper);
        doThrow(new IllegalStateException("ledger unavailable")).when(service)
                .clawbackByOrderItem(any(), any(), any(), any(), any(), any());

        assertThrows(IllegalStateException.class, () -> consumer.onMessage(message()));
        assertThrows(IllegalStateException.class, () -> consumer.onMessage(message()));
        consumer.onMessage(message());

        assertEquals("DEAD_LETTER", record.get().getStatus());
        assertEquals(3, record.get().getRetryCount());
        verify(service, times(3)).clawbackByOrderItem(any(), any(), any(), any(), any(), any());
    }

    private static String message() {
        return "{\"msgId\":\"msg-rf-1\",\"eventVersion\":1,"
                + "\"eventType\":\"REFUND_SUCCESS\",\"bizKey\":\"RF_1\","
                + "\"payload\":\"{\\\"afterSaleId\\\":9000,\\\"orderId\\\":9001,\\\"orderItemId\\\":9002,"
                + "\\\"refundQty\\\":2,\\\"refundAmount\\\":20.00,\\\"refundNo\\\":\\\"RF_1\\\"}\"}";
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
            if (current == null || !"RETRY".equals(current.getStatus())) {
                return 0;
            }
            current.setStatus("PROCESSING");
            current.setLeaseOwner(invocation.getArgument(4));
            current.setLeaseUntil(invocation.getArgument(5));
            return 1;
        });
        when(mapper.markClaimSuccess(any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            final EventConsumeRecord current = record.get();
            current.setStatus("SUCCESS");
            current.setLeaseOwner(null);
            current.setLeaseUntil(null);
            return 1;
        });
        when(mapper.markClaimFailure(any(), any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            final EventConsumeRecord current = record.get();
            current.setRetryCount(current.getRetryCount() + 1);
            current.setStatus(current.getRetryCount() >= 3 ? "DEAD_LETTER" : "RETRY");
            current.setLeaseOwner(null);
            current.setLeaseUntil(null);
            return 1;
        });
        return mapper;
    }
}
