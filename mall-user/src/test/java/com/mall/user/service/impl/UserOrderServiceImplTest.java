package com.mall.user.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import com.mall.api.trade.dto.OrderDTO;
import com.mall.api.station.StationPeriodAvailability;
import com.mall.api.station.StationPeriodAvailabilityReader;
import com.mall.api.user.vo.UserOrderCancelVO;
import com.mall.api.user.vo.UserActionVO;
import com.mall.api.user.vo.UserOrderSubmitVO;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.user.convert.UserConvert;
import com.mall.user.entity.OrdOrder;
import com.mall.user.entity.OrdOrderItem;
import com.mall.user.entity.OrdCart;
import com.mall.user.entity.SalePublishPeriod;
import com.mall.user.entity.SalePublishSku;
import com.mall.user.mapper.OrdCartMapper;
import com.mall.user.mapper.OrdFulfillmentTrackMapper;
import com.mall.user.mapper.OrdOrderItemMapper;
import com.mall.user.mapper.OrdOrderMapper;
import com.mall.user.mapper.OrdOrderStatusLogMapper;
import com.mall.user.mapper.PayTradeMapper;
import com.mall.user.mapper.PrdProductMapper;
import com.mall.user.mapper.PrdSkuMapper;
import com.mall.user.mapper.SalePublishPeriodMapper;
import com.mall.user.mapper.SalePublishSkuMapper;
import com.mall.user.mapper.UsrUserMapper;
import com.mall.user.service.InventoryCommandGateway;
import com.mall.user.service.TradeDeliveryConfirmationGateway;
import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserOrderServiceImplTest {

    @Mock
    private OrdOrderMapper orderMapper;

    @Mock
    private OrdOrderItemMapper orderItemMapper;

    @Mock
    private OrdFulfillmentTrackMapper fulfillmentTrackMapper;

    @Mock
    private OrdCartMapper cartMapper;

    @Mock
    private SalePublishPeriodMapper periodMapper;

    @Mock
    private SalePublishSkuMapper publishSkuMapper;

    @Mock
    private PrdProductMapper productMapper;

    @Mock
    private PrdSkuMapper skuMapper;

    @Mock
    private OrdOrderStatusLogMapper orderStatusLogMapper;

    @Mock
    private PayTradeMapper payTradeMapper;

    @Mock
    private UserConvert userConvert;

    @Mock
    private InventoryCommandGateway inventoryCommandGateway;

    @Mock
    private OutboxPublisher outboxPublisher;

    @Mock
    private StationPeriodAvailabilityReader stationPeriodAvailabilityReader;

    @Mock
    private TradeDeliveryConfirmationGateway deliveryConfirmationGateway;

    @Mock
    private UsrUserMapper userMapper;

    @InjectMocks
    private UserOrderServiceImpl userOrderService;

    @BeforeEach
    void setUpAvailability() {
        org.mockito.Mockito.lenient().when(userMapper.lockById(any())).thenReturn(740001L);
        org.mockito.Mockito.lenient().when(stationPeriodAvailabilityReader.requireAvailable(any(), any()))
                .thenAnswer(invocation -> new StationPeriodAvailability(
                        730001L, 440100L, 4401L, 730001L, invocation.getArgument(1)));
    }

    @Test
    void submitOrder_createsPendingOrderInvalidatesCartAndEnqueuesAggregatedInventoryRequest() {
        final UserOrderSubmitVO request = new UserOrderSubmitVO();
        request.setStationId(730001L);
        request.setPickupName("张三");
        request.setPickupMobile("13800000000");
        request.setIdempotentKey("ORDER-CREATE-1");
        request.setCartItemIds(List.of(1L, 2L, 3L));
        final OrdCart cart = new OrdCart();
        cart.setId(1L);
        cart.setUserId(740001L);
        cart.setCityId(440100L);
        cart.setStationId(730001L);
        cart.setPeriodId(750001L);
        cart.setProductId(610001L);
        cart.setSkuId(620001L);
        cart.setQty(2L);
        final OrdCart samePeriod = new OrdCart();
        samePeriod.setId(2L);
        samePeriod.setUserId(740001L);
        samePeriod.setCityId(440100L);
        samePeriod.setStationId(730001L);
        samePeriod.setPeriodId(750001L);
        samePeriod.setProductId(610001L);
        samePeriod.setSkuId(620001L);
        samePeriod.setQty(3L);
        final OrdCart anotherPeriod = new OrdCart();
        anotherPeriod.setId(3L);
        anotherPeriod.setUserId(740001L);
        anotherPeriod.setCityId(440100L);
        anotherPeriod.setStationId(730001L);
        anotherPeriod.setPeriodId(750002L);
        anotherPeriod.setProductId(610001L);
        anotherPeriod.setSkuId(620001L);
        anotherPeriod.setQty(4L);
        final SalePublishPeriod period = period(750001L);
        final SalePublishPeriod secondPeriod = period(750002L);
        final SalePublishSku publishSku = new SalePublishSku();
        publishSku.setPeriodId(750001L);
        publishSku.setProductId(610001L);
        publishSku.setSkuId(620001L);
        publishSku.setSupplierId(710001L);
        publishSku.setSalePrice(new BigDecimal("10.00"));
        publishSku.setPlannedStockQty(10L);
        publishSku.setSoldQty(0L);
        publishSku.setLockedQty(0L);
        publishSku.setStatus(1L);
        when(cartMapper.selectList(any())).thenReturn(List.of(cart, samePeriod, anotherPeriod));
        when(periodMapper.selectById(750001L)).thenReturn(period);
        when(periodMapper.selectById(750002L)).thenReturn(secondPeriod);
        when(publishSkuMapper.selectOne(any())).thenReturn(publishSku);

        userOrderService.submitOrder(740001L, request);

        final ArgumentCaptor<OrdOrder> insertedOrder = ArgumentCaptor.forClass(OrdOrder.class);
        verify(orderMapper).insert(insertedOrder.capture());
        assertEquals(10L, insertedOrder.getValue().getInventoryLockStatus());
        verify(cartMapper, times(3)).updateById(any(OrdCart.class));
        verify(inventoryCommandGateway, never()).lock(any(), any(), any());
        verify(inventoryCommandGateway, never()).release(any(), any(), any());
        final ArgumentCaptor<EventEnvelope> event = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(event.capture());
        assertEquals("INVENTORY_LOCK_REQUESTED", event.getValue().getEventType());
        @SuppressWarnings("unchecked")
        final java.util.Map<String, Object> payload = (java.util.Map<String, Object>) event.getValue().getPayload();
        assertEquals(request.getIdempotentKey(), payload.get("idempotentKey"));
        @SuppressWarnings("unchecked")
        final List<java.util.Map<String, Object>> items =
                (List<java.util.Map<String, Object>>) payload.get("items");
        assertEquals(List.of(
                java.util.Map.of("periodId", 750001L, "skuId", 620001L, "quantity", 5L),
                java.util.Map.of("periodId", 750002L, "skuId", 620001L, "quantity", 4L)), items);
    }

    @Test
    void submitOrder_duplicateIdempotentKeyReturnsOriginalWithoutWritingAgain() {
        final UserOrderSubmitVO request = new UserOrderSubmitVO();
        request.setStationId(730001L);
        request.setPickupName("张三");
        request.setPickupMobile("13800000000");
        request.setIdempotentKey("ORDER-CREATE-1");
        final OrdOrder existing = new OrdOrder();
        existing.setId(761000L);
        existing.setUserId(740001L);
        existing.setInventoryLockStatus(10L);
        final OrderDTO dto = new OrderDTO();
        dto.setId(existing.getId());
        dto.setInventoryLockStatus(10L);
        when(orderMapper.selectOne(any())).thenReturn(existing);
        when(userConvert.toOrderDTO(existing)).thenReturn(dto);

        final OrderDTO result = userOrderService.submitOrder(740001L, request);

        assertEquals(761000L, result.getId());
        assertEquals(10L, result.getInventoryLockStatus());
        verify(orderMapper, never()).insert(any(OrdOrder.class));
        verify(orderItemMapper, never()).insert(any(OrdOrderItem.class));
        verify(cartMapper, never()).updateById(any(OrdCart.class));
        verify(outboxPublisher, never()).enqueue(any());
        verify(inventoryCommandGateway, never()).lock(any(), any(), any());
    }

    @Test
    void submitOrder_derivesCityRegionAndLeaderFromStationAvailability() {
        final UserOrderSubmitVO request = new UserOrderSubmitVO();
        request.setStationId(730001L);
        request.setPickupName("张三");
        request.setPickupMobile("13800000000");
        request.setIdempotentKey("ORDER-AUTHORITY-1");
        final OrdCart cart = new OrdCart();
        cart.setId(1L);
        cart.setUserId(740001L);
        cart.setCityId(440100L);
        cart.setStationId(730001L);
        cart.setPeriodId(750001L);
        cart.setProductId(610001L);
        cart.setSkuId(620001L);
        cart.setQty(1L);
        final SalePublishSku publishSku = new SalePublishSku();
        publishSku.setPeriodId(750001L);
        publishSku.setProductId(610001L);
        publishSku.setSkuId(620001L);
        publishSku.setSupplierId(710001L);
        publishSku.setSalePrice(new BigDecimal("10.00"));
        publishSku.setPlannedStockQty(10L);
        publishSku.setStatus(1L);
        when(cartMapper.selectList(any())).thenReturn(List.of(cart));
        when(periodMapper.selectById(750001L)).thenReturn(period(750001L));
        when(publishSkuMapper.selectOne(any())).thenReturn(publishSku);

        userOrderService.submitOrder(740001L, request);

        final ArgumentCaptor<OrdOrder> order = ArgumentCaptor.forClass(OrdOrder.class);
        verify(orderMapper).insert(order.capture());
        assertEquals(440100L, order.getValue().getCityId());
        assertEquals(4401L, order.getValue().getRegionId());
        assertEquals(730001L, order.getValue().getLeaderId());
    }

    @Test
    void submitOrder_limitIncludesExistingActiveOrders() {
        final UserOrderSubmitVO request = new UserOrderSubmitVO();
        request.setStationId(730001L);
        request.setPickupName("张三");
        request.setPickupMobile("13800000000");
        request.setIdempotentKey("ORDER-LIMIT-1");
        final OrdCart cart = new OrdCart();
        cart.setId(1L);
        cart.setUserId(740001L);
        cart.setCityId(440100L);
        cart.setStationId(730001L);
        cart.setPeriodId(750001L);
        cart.setProductId(610001L);
        cart.setSkuId(620001L);
        cart.setQty(1L);
        final SalePublishSku publishSku = new SalePublishSku();
        publishSku.setPeriodId(750001L);
        publishSku.setProductId(610001L);
        publishSku.setSkuId(620001L);
        publishSku.setSupplierId(710001L);
        publishSku.setSalePrice(new BigDecimal("10.00"));
        publishSku.setLimitQty(2L);
        publishSku.setPlannedStockQty(10L);
        publishSku.setStatus(1L);
        final OrdOrder activeOrder = new OrdOrder();
        activeOrder.setId(760900L);
        activeOrder.setUserId(740001L);
        activeOrder.setTradeStatus(20L);
        final OrdOrderItem activeItem = new OrdOrderItem();
        activeItem.setOrderId(activeOrder.getId());
        activeItem.setPeriodId(750001L);
        activeItem.setSkuId(620001L);
        activeItem.setQty(2L);
        when(cartMapper.selectList(any())).thenReturn(List.of(cart));
        when(orderMapper.selectList(any())).thenReturn(List.of(activeOrder));
        when(orderItemMapper.selectList(any())).thenReturn(List.of(activeItem));
        when(publishSkuMapper.selectOne(any())).thenReturn(publishSku);

        assertThrows(BusinessException.class, () -> userOrderService.submitOrder(740001L, request));
    }

    @Test
    void cancelWaitPayOrder_success() {
        final UserOrderCancelVO request = new UserOrderCancelVO();
        request.setCancelReason("不想买了");
        final OrdOrder order = new OrdOrder();
        order.setId(761001L);
        order.setUserId(740001L);
        order.setTradeStatus(10L);
        order.setPayStatus(10L);
        final OrdOrderItem item = new OrdOrderItem();
        item.setOrderId(761001L);
        item.setPeriodId(750001L);
        item.setSkuId(620001L);
        item.setQty(2L);
        final OrderDTO dto = new OrderDTO();
        dto.setId(761001L);
        dto.setTradeStatus(40L);
        dto.setPayStatus(10L);
        when(orderMapper.selectById(761001L)).thenReturn(order);
        when(payTradeMapper.selectList(any())).thenReturn(List.of());
        when(orderItemMapper.selectList(any())).thenReturn(List.of(item));
        when(userConvert.toOrderDTO(order)).thenReturn(dto);

        final OrderDTO result = userOrderService.cancelWaitPayOrder(761001L, 740001L, request);

        assertEquals(40L, order.getTradeStatus());
        assertEquals(10L, order.getPayStatus());
        assertEquals(40L, result.getTradeStatus());
        assertEquals(10L, result.getPayStatus());
        verify(orderMapper).updateById(order);
        verify(inventoryCommandGateway, Mockito.never()).release("761001", 740001L, "ORDER-CANCEL-761001");
        final ArgumentCaptor<EventEnvelope> event = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(event.capture());
        assertEquals("INVENTORY_RELEASE_REQUESTED", event.getValue().getEventType());
        @SuppressWarnings("unchecked")
        final java.util.Map<String, Object> payload =
                (java.util.Map<String, Object>) event.getValue().getPayload();
        assertEquals(List.of(java.util.Map.of(
                "periodId", 750001L, "skuId", 620001L, "quantity", 2L)), payload.get("items"));
    }

    @Test
    void cancelWaitPayOrder_paidOrder_throwConflict() {
        final UserOrderCancelVO request = new UserOrderCancelVO();
        request.setCancelReason("不想买了");
        final OrdOrder order = new OrdOrder();
        order.setId(761002L);
        order.setUserId(740001L);
        order.setTradeStatus(20L);
        order.setPayStatus(30L);
        when(orderMapper.selectById(761002L)).thenReturn(order);

        assertThrows(BusinessException.class,
                () -> userOrderService.cancelWaitPayOrder(761002L, 740001L, request));
    }

    @Test
    void confirmOrderReceipt_requiresOrderItemId() {
        final UserActionVO request = new UserActionVO();

        assertThrows(BusinessException.class,
                () -> userOrderService.confirmOrderReceipt(761003L, 740001L, request));
    }

    @Test
    void confirmOrderReceipt_partialItem_keepsOrderOpen() {
        final UserActionVO request = new UserActionVO();
        request.setOrderItemId(761041L); request.setDeliveryStationId(9001L); request.setPickedQty(1L); request.setIdempotentKey("receipt-1");
        userOrderService.confirmOrderReceipt(761004L, 740001L, request);
        verify(deliveryConfirmationGateway).confirm(any(), org.mockito.Mockito.eq(740001L));
    }

    @Test
    void confirmOrderReceipt_lastItem_completesOrder() {
        final UserActionVO request = new UserActionVO();
        request.setOrderItemId(761051L); request.setDeliveryStationId(9001L); request.setPickedQty(2L); request.setIdempotentKey("receipt-2");
        userOrderService.confirmOrderReceipt(761005L, 740001L, request);
        verify(deliveryConfirmationGateway).confirm(any(), org.mockito.Mockito.eq(740001L));
    }

    @Test
    void reorder_waitPayOrder_rejected() {
        final UserActionVO request = new UserActionVO();
        final OrdOrder order = new OrdOrder();
        order.setId(761006L);
        order.setUserId(740001L);
        order.setTradeStatus(10L);
        when(orderMapper.selectById(order.getId())).thenReturn(order);

        assertThrows(BusinessException.class, () -> userOrderService.reorder(order.getId(), 740001L, request));
    }

    private OrdOrder paidPickupOrder(final Long id) {
        final OrdOrder order = new OrdOrder();
        order.setId(id);
        order.setUserId(740001L);
        order.setTradeStatus(20L);
        order.setPayStatus(30L);
        order.setFulfillStatus(60L);
        return order;
    }

    private OrdOrderItem orderItem(final Long id, final Long orderId, final Long fulfillStatus) {
        final OrdOrderItem item = new OrdOrderItem();
        item.setId(id);
        item.setOrderId(orderId);
        item.setFulfillStatus(fulfillStatus);
        return item;
    }

    private SalePublishPeriod period(final Long id) {
        final SalePublishPeriod period = new SalePublishPeriod();
        period.setId(id);
        period.setStatus(20L);
        period.setWarehouseId(50001L);
        period.setSaleStartTime(LocalDateTime.now().minusHours(1));
        period.setActualCutoffTime(LocalDateTime.now().plusHours(1));
        return period;
    }
}
