package com.mall.trade.mq;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecord;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.trade.service.OrderDeliveryBindingService;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;

class OrderItemDeliveryBoundConsumerTest {

    @Test
    void bindsEveryStableOrderItemOnlyOnceForDuplicateMqDelivery() {
        final OrderDeliveryBindingService service = Mockito.mock(OrderDeliveryBindingService.class);
        final EventConsumeRecordMapper records = statefulMapper();
        final OrderItemDeliveryBoundConsumer consumer = new OrderItemDeliveryBoundConsumer(
                new ObjectMapper(), service, records, metrics(), "mall_trade_group");
        final String message = "{\"msgId\":\"msg-bind-1\",\"eventVersion\":1,"
                + "\"eventType\":\"ORDER_ITEM_DELIVERY_BOUND\",\"bizKey\":\"PERIOD-1\","
                + "\"payload\":{\"bindings\":[{\"orderId\":761001,\"orderItemId\":762001,"
                + "\"stationId\":720001,\"skuId\":751001,\"deliveryStationId\":786101}]}}";

        consumer.onMessage(message);
        consumer.onMessage(message);

        @SuppressWarnings("rawtypes")
        final ArgumentCaptor<java.util.List> bindings = ArgumentCaptor.forClass(java.util.List.class);
        verify(service, times(1)).bind(bindings.capture());
        final OrderDeliveryBindingService.Binding binding =
                (OrderDeliveryBindingService.Binding) bindings.getValue().get(0);
        assertEquals(762001L, binding.orderItemId());
        assertEquals(786101L, binding.deliveryStationId());
    }

    @SuppressWarnings("unchecked")
    private static ObjectProvider<EventRuntimeMetrics> metrics() {
        return Mockito.mock(ObjectProvider.class);
    }

    private static EventConsumeRecordMapper statefulMapper() {
        final AtomicReference<EventConsumeRecord> current = new AtomicReference<>();
        final EventConsumeRecordMapper mapper = Mockito.mock(EventConsumeRecordMapper.class);
        when(mapper.find(any(), any(), any(), any())).thenAnswer(invocation -> current.get());
        doAnswer(invocation -> {
            final EventConsumeRecord record = invocation.getArgument(0);
            record.setId(1L);
            current.set(record);
            return 1;
        }).when(mapper).insert(any(EventConsumeRecord.class));
        when(mapper.markClaimSuccess(any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            current.get().setStatus("SUCCESS");
            return 1;
        });
        return mapper;
    }
}
