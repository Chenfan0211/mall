package com.mall.settlement;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.api.supplier.vo.DeliveryInboundResultVO;
import com.mall.common.event.EventConsumeRecord;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.supplier.service.DeliveryService;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class SupplierEventListenersTest {

    @Test
    void inboundReceivedUsesStableDeliveryItemIdsEvenWhenSkusRepeat() {
        final DeliveryService deliveries = Mockito.mock(DeliveryService.class);
        final SupplierEventListeners.InboundReceivedListener listener =
                new SupplierEventListeners.InboundReceivedListener(new ObjectMapper(), statefulMapper(),
                        EventRuntimeMetrics.noop(), deliveries, "mall_settlement_test");
        final String message = "{\"msgId\":\"inbound-1\",\"bizKey\":\"INBOUND-9:batch-1\","
                + "\"eventType\":\"INBOUND_RECEIVED\",\"eventVersion\":1,\"payload\":{"
                + "\"deliveryId\":7,\"inboundId\":9,\"items\":["
                + "{\"deliveryItemId\":71,\"purchaseItemId\":61,\"skuId\":100,"
                + "\"receivedQty\":2,\"rejectedQty\":0,\"damagedQty\":0},"
                + "{\"deliveryItemId\":72,\"purchaseItemId\":62,\"skuId\":100,"
                + "\"receivedQty\":1,\"rejectedQty\":1,\"damagedQty\":1}]}}";

        assertDoesNotThrow(() -> listener.onMessage(message));

        final ArgumentCaptor<DeliveryInboundResultVO> command =
                ArgumentCaptor.forClass(DeliveryInboundResultVO.class);
        verify(deliveries).applyInboundResultFromWms(command.capture());
        assertEquals(71L, command.getValue().getItems().get(0).getDeliveryItemId());
        assertEquals(72L, command.getValue().getItems().get(1).getDeliveryItemId());
        assertEquals(2L, command.getValue().getItems().get(1).getRejectedQty());
        verify(deliveries, never()).listDeliveryItems(any());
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
        when(mapper.markClaimSuccess(any(), any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            record.get().setStatus("SUCCESS");
            return 1;
        });
        return mapper;
    }
}
