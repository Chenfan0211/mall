package com.mall.payment.mq;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecord;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.payment.service.PaymentCommandService;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class PaymentOrderPayTimeoutConsumerTest {

    @Test
    void duplicateTimeoutEventClosesPaymentOnlyOnceByOrderNo() {
        final PaymentCommandService commandService = Mockito.mock(PaymentCommandService.class);
        final PaymentOrderPayTimeoutConsumer consumer = new PaymentOrderPayTimeoutConsumer(
                new ObjectMapper(), commandService, statefulMapper(), EventRuntimeMetrics.noop(),
                "mall_payment_test_group");
        final String message = "{\"msgId\":\"timeout-1\",\"bizKey\":\"ORD-1\","
                + "\"eventType\":\"ORDER_PAY_TIMEOUT\",\"eventVersion\":1,"
                + "\"payload\":{\"orderId\":1,\"orderNo\":\"ORD-1\"}}";

        consumer.onMessage(message);
        consumer.onMessage(message);

        verify(commandService, times(1)).closeForOrderTimeout("ORD-1");
    }

    private static EventConsumeRecordMapper statefulMapper() {
        final AtomicReference<EventConsumeRecord> record = new AtomicReference<>();
        final EventConsumeRecordMapper mapper = Mockito.mock(EventConsumeRecordMapper.class);
        when(mapper.find(any(), any(), any(), any())).thenAnswer(invocation -> record.get());
        when(mapper.insert(any(EventConsumeRecord.class))).thenAnswer(invocation -> {
            final EventConsumeRecord inserted = invocation.getArgument(0);
            inserted.setId(1L);
            record.set(inserted);
            return 1;
        });
        when(mapper.claimAvailable(any(), any(), any(), any(), any(), any(), any())).thenReturn(0);
        when(mapper.markClaimSuccess(any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            final EventConsumeRecord current = record.get();
            current.setStatus("SUCCESS");
            current.setLeaseOwner(null);
            current.setLeaseUntil(null);
            return 1;
        });
        return mapper;
    }
}
