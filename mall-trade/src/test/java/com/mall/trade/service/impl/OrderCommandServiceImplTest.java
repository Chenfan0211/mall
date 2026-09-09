package com.mall.trade.service.impl;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mall.api.trade.dto.OrderDTO;
import com.mall.common.exception.BusinessException;
import com.mall.trade.convert.TradeConvert;
import com.mall.trade.entity.OrdOrder;
import com.mall.trade.entity.OrdOrderItem;
import com.mall.trade.mapper.OrdOrderItemMapper;
import com.mall.trade.mapper.OrdOrderMapper;
import com.mall.trade.mapper.OrdOrderStatusLogMapper;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.trade.service.InventorySaleGateway;
import com.mall.trade.service.OrderInventorySagaService;
import java.util.List;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderCommandServiceImplTest {
    @Mock private OrdOrderMapper orderMapper;
    @Mock private OrdOrderStatusLogMapper statusLogMapper;
    @Mock private OrdOrderItemMapper orderItemMapper;
    @Mock private TradeConvert tradeConvert;
    @Mock private InventorySaleGateway inventorySaleGateway;
    @Mock private OrderInventorySagaService inventorySagaService;
    @Mock private OutboxPublisher outboxPublisher;
    @InjectMocks private OrderCommandServiceImpl service;

    @Test
    void markPaid_rejectsClosedOrder() {
        final OrdOrder order = new OrdOrder();
        order.setId(1L);
        order.setOrderNo("ORD-1");
        order.setTradeStatus(30L);
        order.setPayStatus(10L);
        when(orderMapper.selectOne(any())).thenReturn(order);
        assertThrows(BusinessException.class, () -> service.markPaid("ORD-1", "PAY-1", "idem-1"));
    }

    @Test
    void markPaid_isIdempotentWhenAlreadyPaid() {
        final OrdOrder order = new OrdOrder();
        order.setId(1L);
        order.setOrderNo("ORD-1");
        order.setTradeStatus(20L);
        order.setPayStatus(30L);
        final OrderDTO dto = new OrderDTO();
        when(orderMapper.selectOne(any())).thenReturn(order);
        when(tradeConvert.toOrderDTO(order)).thenReturn(dto);
        service.markPaid("ORD-1", "PAY-1", "idem-1");
    }

    @Test
    void markPaidPublishesSaleRequestWithStableInventoryItems() {
        final OrdOrder order = new OrdOrder();
        order.setId(1L);
        order.setOrderNo("ORD-1");
        order.setUserId(7L);
        order.setTradeStatus(10L);
        order.setPayStatus(10L);
        final OrdOrderItem item = new OrdOrderItem();
        item.setOrderId(1L);
        item.setPeriodId(101L);
        item.setSkuId(9L);
        item.setQty(2L);
        when(orderMapper.selectOne(any())).thenReturn(order);
        when(orderMapper.markPaidIfWaiting(any(), any())).thenReturn(1);
        when(orderItemMapper.selectList(any())).thenReturn(List.of(item));

        service.markPaid("ORD-1", "PAY-1", "idem-1");

        final ArgumentCaptor<EventEnvelope> event = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(event.capture());
        @SuppressWarnings("unchecked")
        final java.util.Map<String, Object> payload =
                (java.util.Map<String, Object>) event.getValue().getPayload();
        assertEquals(List.of(java.util.Map.of(
                "periodId", 101L, "skuId", 9L, "quantity", 2L)), payload.get("items"));
    }

    @Test
    void retryInventorySaleConfirmation_callsWmsThenConvergesLocalSaga() {
        final OrdOrder order = inventorySagaOrder(60L, 1L);
        final OrderDTO dto = new OrderDTO();
        when(orderMapper.selectOne(any())).thenReturn(order);
        when(tradeConvert.toOrderDTO(order)).thenReturn(dto);

        assertEquals(dto, service.retryInventorySaleConfirmation("ORD-1", "retry-sale-2"));

        verify(inventorySaleGateway).confirmSold("ORD-1", 0L, "retry-sale-2");
        verify(inventorySagaService).markSold("ORD-1");
        assertEquals(30L, order.getInventoryLockStatus());
    }

    @Test
    void retryInventoryRelease_callsWmsThenConvergesLocalSaga() {
        final OrdOrder order = inventorySagaOrder(70L, 2L);
        final OrderDTO dto = new OrderDTO();
        when(orderMapper.selectOne(any())).thenReturn(order);
        when(tradeConvert.toOrderDTO(order)).thenReturn(dto);

        assertEquals(dto, service.retryInventoryRelease("ORD-1", "retry-release-3"));

        verify(inventorySaleGateway).release("ORD-1", 0L, "retry-release-3");
        verify(inventorySagaService).markReleased("ORD-1");
        assertEquals(40L, order.getInventoryLockStatus());
    }

    @Test
    void retryInventorySaleConfirmation_gatewayFailureRecordsRetryWithoutPretendingSuccess() {
        final OrdOrder order = inventorySagaOrder(60L, 1L);
        when(orderMapper.selectOne(any())).thenReturn(order);
        doThrow(new BusinessException(com.mall.common.result.CommonErrorCode.CONFLICT, "wms unavailable"))
                .when(inventorySaleGateway).confirmSold("ORD-1", 0L, "retry-sale-2");

        assertThrows(BusinessException.class,
                () -> service.retryInventorySaleConfirmation("ORD-1", "retry-sale-2"));

        verify(orderMapper).recordInventoryRetryFailure(eq("ORD-1"), eq(60L), eq("wms unavailable"), any());
        verify(inventorySagaService, never()).markSold(anyString());
    }

    @Test
    void timeoutClosePublishesPaymentTimeoutAndInventoryReleaseInSameTradeTransaction() {
        final OrdOrder order = inventorySagaOrder(20L, 0L);
        order.setTradeStatus(10L);
        order.setPayStatus(10L);
        final OrdOrderItem item = new OrdOrderItem();
        item.setOrderId(1L);
        item.setPeriodId(101L);
        item.setSkuId(9L);
        item.setQty(1L);
        when(orderMapper.selectOne(any())).thenReturn(order);
        when(orderMapper.closeTimeoutIfWaiting(eq(1L), anyString())).thenReturn(1);
        when(orderItemMapper.selectList(any())).thenReturn(List.of(item));

        service.timeoutClose("ORD-1", "timeout-1");

        final ArgumentCaptor<EventEnvelope> events = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher, org.mockito.Mockito.times(2)).enqueue(events.capture());
        assertEquals(List.of("INVENTORY_RELEASE_REQUESTED", "ORDER_PAY_TIMEOUT"),
                events.getAllValues().stream().map(EventEnvelope::getEventType).toList());
    }

    private OrdOrder inventorySagaOrder(final long status, final long retryCount) {
        final OrdOrder order = new OrdOrder();
        order.setId(1L);
        order.setOrderNo("ORD-1");
        order.setInventoryLockStatus(status);
        order.setInventoryLockRetryCount(retryCount);
        return order;
    }
}
