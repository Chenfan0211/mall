package com.mall.payment.mq;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecord;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.payment.service.RefundSubmissionOrchestrator;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

class PaymentRefundRequestedConsumerTest {

    @Test
    void refundRequestedUsesNonTransactionalOrchestratorAndConsumesDuplicateOnce() {
        final RefundSubmissionOrchestrator orchestrator = mock(RefundSubmissionOrchestrator.class);
        final PaymentRefundRequestedConsumer consumer = new PaymentRefundRequestedConsumer(
                new ObjectMapper(), orchestrator, statefulMapper(), metricsProvider(),
                "mall_payment_test_group");
        final String message = "{\"msgId\":\"refund-1\",\"bizKey\":\"RF_1\","
                + "\"eventType\":\"REFUND_REQUESTED\",\"eventVersion\":1,"
                + "\"payload\":{\"refundId\":766001}}";

        consumer.onMessage(message);
        consumer.onMessage(message);

        verify(orchestrator, times(1)).submitRefund(766001L);
    }

    @SuppressWarnings("unchecked")
    private static ObjectProvider<EventRuntimeMetrics> metricsProvider() {
        final ObjectProvider<EventRuntimeMetrics> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable(any())).thenReturn(EventRuntimeMetrics.noop());
        return provider;
    }

    private static EventConsumeRecordMapper statefulMapper() {
        final AtomicReference<EventConsumeRecord> record = new AtomicReference<>();
        final EventConsumeRecordMapper mapper = mock(EventConsumeRecordMapper.class);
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
