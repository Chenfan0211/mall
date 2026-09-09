package com.mall.trade.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.api.trade.dto.OrderDeliveryConfirmResultDTO;
import com.mall.api.trade.vo.OrderDeliveryConfirmCommandVO;
import com.mall.api.wms.dto.DeliveryStationDTO;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.exception.BusinessException;
import com.mall.trade.entity.OrdOrder;
import com.mall.trade.entity.OrdOrderItem;
import com.mall.trade.entity.OrdPickupConfirmRecord;
import com.mall.trade.mapper.OrdOrderItemMapper;
import com.mall.trade.mapper.OrdOrderMapper;
import com.mall.trade.mapper.OrdOrderStatusLogMapper;
import com.mall.trade.mapper.OrdPickupConfirmRecordMapper;
import com.mall.trade.service.DeliveryStationSnapshotGateway;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import com.mall.common.security.MallLoginUser;

@ExtendWith(MockitoExtension.class)
class OrderDeliveryConfirmationServiceImplTest {

    @Mock private OrdOrderMapper orderMapper;
    @Mock private OrdOrderItemMapper orderItemMapper;
    @Mock private OrdPickupConfirmRecordMapper pickupConfirmRecordMapper;
    @Mock private OrdOrderStatusLogMapper statusLogMapper;
    @Mock private DeliveryStationSnapshotGateway deliveryStationGateway;
    @Mock private OutboxPublisher outboxPublisher;
    @InjectMocks private OrderDeliveryConfirmationServiceImpl service;

    @BeforeEach
    void setUpSecurity() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new MallLoginUser(70001L, "station", "role-workbench-h5", 4L, 701L), null,
                List.of(new SimpleGrantedAuthority("trade:order:delivery-confirm"))));
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void confirmDelivered_replaysFirstSnapshotAndCompletesOrderOnlyOnce() {
        final OrdOrder order = order(761001L, 20L, 30L, 60L);
        final OrdOrderItem item = item(762001L, order.getId(), 2L, 1L, 60L, 9001L, 701L);
        when(orderMapper.selectByIdForUpdate(order.getId())).thenReturn(order);
        when(orderItemMapper.selectByIdForUpdate(item.getId())).thenReturn(item);
        when(orderItemMapper.selectByOrderIdForUpdate(order.getId())).thenReturn(List.of(item));
        when(deliveryStationGateway.getDeliveryStation(9001L)).thenReturn(arrivedStation(9001L, 701L));
        final AtomicReference<OrdPickupConfirmRecord> record = new AtomicReference<>();
        when(pickupConfirmRecordMapper.selectByOrderItemAndKeyForUpdate(item.getId(), "pickup-1"))
                .thenAnswer(invocation -> record.get());
        org.mockito.Mockito.doAnswer(invocation -> {
            record.set(invocation.getArgument(0));
            return 1;
        }).when(pickupConfirmRecordMapper).insert(any(OrdPickupConfirmRecord.class));

        final OrderDeliveryConfirmCommandVO command = stationCommand(order.getId(), item.getId(), 1L, "pickup-1");
        final OrderDeliveryConfirmResultDTO first = service.confirmDelivered(command);
        final OrderDeliveryConfirmResultDTO replay = service.confirmDelivered(command);

        assertEquals(2L, first.getPickedQty());
        assertEquals(70L, first.getOrderItemFulfillStatus());
        assertEquals(50L, first.getOrderTradeStatus());
        assertEquals(first.getPickedQty(), replay.getPickedQty());
        verify(orderItemMapper, times(1)).updateById(any(OrdOrderItem.class));
        verify(orderMapper, times(1)).updateById(any(OrdOrder.class));
        final ArgumentCaptor<EventEnvelope> events = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher, times(2)).enqueue(events.capture());
        assertEquals(List.of("ORDER_COMPLETED", "OPERATION_AUDIT"),
                events.getAllValues().stream().map(EventEnvelope::getEventType).toList());
    }

    @Test
    void confirmDelivered_rejectsStationSourceFromUserSubject() {
        final OrdOrder order = order(761001L, 20L, 30L, 60L);
        final OrdOrderItem item = item(762001L, order.getId(), 2L, 0L, 60L, 9001L, 701L);
        when(orderMapper.selectByIdForUpdate(order.getId())).thenReturn(order);
        when(orderItemMapper.selectByIdForUpdate(item.getId())).thenReturn(item);
        final OrderDeliveryConfirmCommandVO command = stationCommand(
                order.getId(), item.getId(), 1L, "pickup-user-spoof");
        command.getOperatorContext().setSubjectType(6L);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.confirmDelivered(command));

        assertEquals("交付确认来源与认证主体不匹配", exception.getMessage());
    }

    @Test
    void confirmDelivered_rejectsUserSourceFromStationSubject() {
        final OrdOrder order = order(761001L, 20L, 30L, 60L);
        final OrdOrderItem item = item(762001L, order.getId(), 2L, 0L, 60L, 9001L, 701L);
        when(orderMapper.selectByIdForUpdate(order.getId())).thenReturn(order);
        when(orderItemMapper.selectByIdForUpdate(item.getId())).thenReturn(item);
        final OrderDeliveryConfirmCommandVO command = stationCommand(
                order.getId(), item.getId(), 1L, "pickup-station-spoof");
        command.setSourceType(OrderDeliveryConfirmCommandVO.SOURCE_USER);
        command.getOperatorContext().setSubjectType(4L);
        command.getOperatorContext().setSubjectId(order.getUserId());

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.confirmDelivered(command));

        assertEquals("交付确认来源与认证主体不匹配", exception.getMessage());
    }

    @Test
    void confirmDelivered_completesOrderWhenSiblingLineWasFullyRefunded() {
        final OrdOrder order = order(761002L, 20L, 30L, 60L);
        final OrdOrderItem item = item(762002L, order.getId(), 1L, 0L, 60L, 9001L, 701L);
        final OrdOrderItem refunded = item(762003L, order.getId(), 1L, 0L, 60L, 9001L, 701L);
        refunded.setRefundedQty(1L);
        when(orderMapper.selectByIdForUpdate(order.getId())).thenReturn(order);
        when(orderItemMapper.selectByIdForUpdate(item.getId())).thenReturn(item);
        when(orderItemMapper.selectByOrderIdForUpdate(order.getId())).thenReturn(List.of(item, refunded));
        when(deliveryStationGateway.getDeliveryStation(9001L)).thenReturn(arrivedStation(9001L, 701L));
        when(pickupConfirmRecordMapper.selectByOrderItemAndKeyForUpdate(item.getId(), "pickup-refunded-sibling"))
                .thenReturn(null);

        final OrderDeliveryConfirmResultDTO result = service.confirmDelivered(
                stationCommand(order.getId(), item.getId(), 1L, "pickup-refunded-sibling"));

        assertEquals(50L, result.getOrderTradeStatus());
        verify(orderMapper).updateById(order);
        verify(outboxPublisher, times(2)).enqueue(any(EventEnvelope.class));
    }

    private static OrderDeliveryConfirmCommandVO stationCommand(
            final Long orderId, final Long orderItemId, final Long qty, final String key) {
        final OrderDeliveryConfirmCommandVO command = new OrderDeliveryConfirmCommandVO();
        command.setOrderId(orderId);
        command.setOrderItemId(orderItemId);
        command.setDeliveryStationId(9001L);
        command.setQty(qty);
        command.setSourceType(OrderDeliveryConfirmCommandVO.SOURCE_STATION);
        command.setIdempotentKey(key);
        command.setOperatorContext(OrderDeliveryConfirmCommandVO.OperatorContext.station(70001L, 701L));
        return command;
    }

    private static OrdOrder order(final Long id, final Long tradeStatus, final Long payStatus, final Long fulfillStatus) {
        final OrdOrder order = new OrdOrder();
        order.setId(id);
        order.setUserId(501L);
        order.setTradeStatus(tradeStatus);
        order.setPayStatus(payStatus);
        order.setFulfillStatus(fulfillStatus);
        return order;
    }

    private static OrdOrderItem item(final Long id, final Long orderId, final Long qty, final Long pickedQty,
            final Long fulfillStatus, final Long deliveryStationId, final Long stationId) {
        final OrdOrderItem item = new OrdOrderItem();
        item.setId(id);
        item.setOrderId(orderId);
        item.setQty(qty);
        item.setPickedQty(pickedQty);
        item.setRefundedQty(0L);
        item.setFulfillStatus(fulfillStatus);
        item.setDeliveryStationId(deliveryStationId);
        item.setStationId(stationId);
        return item;
    }

    private static DeliveryStationDTO arrivedStation(final Long id, final Long stationId) {
        final DeliveryStationDTO station = new DeliveryStationDTO();
        station.setId(id);
        station.setStationId(stationId);
        station.setStatus(20L);
        return station;
    }
}
