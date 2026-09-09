package com.mall.user.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.mall.api.aftersale.dto.AfterSaleDTO;
import com.mall.api.user.vo.UserAfterSaleApplyVO;
import com.mall.api.user.vo.UserActionVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.user.convert.UserConvert;
import com.mall.user.entity.AfsAfterSale;
import com.mall.user.entity.AfsAfterSaleItem;
import com.mall.user.entity.OrdOrder;
import com.mall.user.entity.OrdOrderItem;
import com.mall.user.mapper.AfsAfterSaleItemMapper;
import com.mall.user.mapper.AfsAfterSaleMapper;
import com.mall.user.mapper.AfsReturnRecordMapper;
import com.mall.user.mapper.OrdOrderItemMapper;
import com.mall.user.mapper.OrdOrderMapper;
import com.mall.user.service.OrderItemAfterSaleGateway;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserAfterSaleServiceImplTest {

    @Mock
    private AfsAfterSaleMapper afterSaleMapper;

    @Mock
    private AfsAfterSaleItemMapper afterSaleItemMapper;

    @Mock
    private AfsReturnRecordMapper returnRecordMapper;

    @Mock
    private OrdOrderMapper orderMapper;

    @Mock
    private OrdOrderItemMapper orderItemMapper;

    @Mock
    private UserConvert userConvert;

    @Mock
    private OrderItemAfterSaleGateway orderItemAfterSaleGateway;

    @Mock
    private OutboxPublisher outboxPublisher;

    @InjectMocks
    private UserAfterSaleServiceImpl afterSaleService;

    @Test
    void applyAfterSale_success() {
        final UserAfterSaleApplyVO request = buildRequest();
        final OrdOrderItem item = buildItem();
        final OrdOrder order = buildOrder();
        final AfterSaleDTO dto = new AfterSaleDTO();
        dto.setStatus(10L);
        when(orderItemMapper.selectById(762005L)).thenReturn(item);
        when(orderMapper.selectById(761005L)).thenReturn(order);
        when(userConvert.toAfterSaleDTO(any(AfsAfterSale.class))).thenReturn(dto);

        final AfterSaleDTO result = afterSaleService.applyAfterSale(740001L, request);

        assertEquals(10L, result.getStatus());
        final ArgumentCaptor<AfsAfterSale> afterSaleCaptor = ArgumentCaptor.forClass(AfsAfterSale.class);
        verify(afterSaleMapper).insert(afterSaleCaptor.capture());
        assertEquals(10L, afterSaleCaptor.getValue().getReservationConfirmStatus());
        verify(orderItemAfterSaleGateway).reserve(any(), org.mockito.ArgumentMatchers.eq(762005L),
                org.mockito.ArgumentMatchers.eq(1L));
        verify(orderItemMapper, never()).updateById(item);
        final ArgumentCaptor<EventEnvelope> eventCaptor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(eventCaptor.capture());
        assertEquals("ORDER_ITEM_AFTERSALE_RESERVATION_CONFIRM", eventCaptor.getValue().getEventType());
        final java.util.Map<?, ?> payload = (java.util.Map<?, ?>) eventCaptor.getValue().getPayload();
        assertEquals(762005L, payload.get("orderItemId"));
        assertEquals(1L, payload.get("qty"));
    }

    @Test
    void applyAfterSale_replaySameUserAndKey_returnsFirstAfterSaleWithoutReservingAgain() {
        final UserAfterSaleApplyVO request = buildRequest();
        final AfsAfterSale existing = new AfsAfterSale();
        existing.setId(900201L);
        existing.setUserId(740001L);
        existing.setAfterSaleType(request.getAfterSaleType());
        existing.setRefundAmount(request.getRefundAmount());
        final AfsAfterSaleItem existingItem = new AfsAfterSaleItem();
        existingItem.setAfterSaleId(existing.getId());
        existingItem.setOrderItemId(request.getOrderItemId());
        existingItem.setApplyQty(request.getApplyQty());
        final AfterSaleDTO dto = new AfterSaleDTO();
        when(afterSaleMapper.selectOne(any())).thenReturn(existing);
        when(afterSaleItemMapper.selectOne(any())).thenReturn(existingItem);
        when(userConvert.toAfterSaleDTO(existing)).thenReturn(dto);

        assertEquals(dto, afterSaleService.applyAfterSale(740001L, request));

        verify(orderItemAfterSaleGateway, never()).reserve(any(), any(), any());
        verify(afterSaleMapper, never()).insert(any(AfsAfterSale.class));
    }

    @Test
    void applyAfterSale_sameKeyWithDifferentFingerprint_returnsConflict() {
        final UserAfterSaleApplyVO request = buildRequest();
        final AfsAfterSale existing = new AfsAfterSale();
        existing.setId(900202L);
        existing.setUserId(740001L);
        existing.setAfterSaleType(request.getAfterSaleType());
        existing.setRefundAmount(request.getRefundAmount());
        final AfsAfterSaleItem existingItem = new AfsAfterSaleItem();
        existingItem.setAfterSaleId(existing.getId());
        existingItem.setOrderItemId(request.getOrderItemId());
        existingItem.setApplyQty(request.getApplyQty() + 1L);
        when(afterSaleMapper.selectOne(any())).thenReturn(existing);
        when(afterSaleItemMapper.selectOne(any())).thenReturn(existingItem);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> afterSaleService.applyAfterSale(740001L, request));

        assertEquals("409", exception.getErrorCode().getCode());
        verify(orderItemAfterSaleGateway, never()).reserve(any(), any(), any());
    }

    @Test
    void applyAfterSale_databaseUniqueRace_returnsConflictWithoutReservation() {
        final UserAfterSaleApplyVO request = buildRequest();
        final OrdOrderItem item = buildItem();
        final OrdOrder order = buildOrder();
        when(orderItemMapper.selectById(762005L)).thenReturn(item);
        when(orderMapper.selectById(761005L)).thenReturn(order);
        org.mockito.Mockito.doThrow(new org.springframework.dao.DuplicateKeyException("duplicate"))
                .when(afterSaleMapper).insert(any(AfsAfterSale.class));

        assertThrows(BusinessException.class, () -> afterSaleService.applyAfterSale(740001L, request));

        verify(orderItemAfterSaleGateway, never()).reserve(any(), any(), any());
    }

    @Test
    void applyAfterSale_localPersistenceFails_leavesTemporaryLeaseForDomainCleanup() {
        final UserAfterSaleApplyVO request = buildRequest();
        final OrdOrderItem item = buildItem();
        final OrdOrder order = buildOrder();
        when(orderItemMapper.selectById(762005L)).thenReturn(item);
        when(orderMapper.selectById(761005L)).thenReturn(order);
        org.mockito.Mockito.doThrow(new IllegalStateException("local insert failed"))
                .when(afterSaleItemMapper).insert(any(AfsAfterSaleItem.class));

        assertThrows(IllegalStateException.class, () -> afterSaleService.applyAfterSale(740001L, request));

        verify(orderItemAfterSaleGateway).reserve(any(), org.mockito.ArgumentMatchers.eq(762005L),
                org.mockito.ArgumentMatchers.eq(1L));
        org.mockito.Mockito.verifyNoMoreInteractions(orderItemAfterSaleGateway);
        verify(outboxPublisher, never()).enqueue(any(EventEnvelope.class));
    }

    @Test
    void applyAfterSale_overRemainQty_throwConflict() {
        final UserAfterSaleApplyVO request = buildRequest();
        request.setApplyQty(3L);
        final OrdOrderItem item = buildItem();
        final OrdOrder order = buildOrder();
        when(orderItemMapper.selectById(762005L)).thenReturn(item);
        when(orderMapper.selectById(761005L)).thenReturn(order);

        assertThrows(BusinessException.class, () -> afterSaleService.applyAfterSale(740001L, request));
    }

    @Test
    void applyAfterSale_missingSalePrice_throwConflict() {
        final UserAfterSaleApplyVO request = buildRequest();
        final OrdOrderItem item = buildItem();
        item.setSalePrice(null);
        final OrdOrder order = buildOrder();
        when(orderItemMapper.selectById(762005L)).thenReturn(item);
        when(orderMapper.selectById(761005L)).thenReturn(order);

        assertThrows(BusinessException.class, () -> afterSaleService.applyAfterSale(740001L, request));
    }

    @Test
    void cancelAfterSale_enqueuesDurableReleaseWithoutRemoteCall() {
        final AfsAfterSale afterSale = new AfsAfterSale();
        afterSale.setId(900101L);
        afterSale.setUserId(740001L);
        afterSale.setStatus(10L);
        final AfsAfterSaleItem item = new AfsAfterSaleItem();
        item.setOrderItemId(762005L);
        final UserActionVO request = new UserActionVO();
        when(afterSaleMapper.selectById(900101L)).thenReturn(afterSale);
        when(afterSaleItemMapper.selectList(any())).thenReturn(java.util.List.of(item));

        assertEquals(true, afterSaleService.cancelAfterSale(900101L, 740001L, request));

        verifyNoInteractions(orderItemAfterSaleGateway);
        final ArgumentCaptor<EventEnvelope> eventCaptor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(eventCaptor.capture());
        assertEquals("ORDER_ITEM_AFTERSALE_RESERVATION_RELEASE", eventCaptor.getValue().getEventType());
        final java.util.Map<?, ?> payload = (java.util.Map<?, ?>) eventCaptor.getValue().getPayload();
        assertEquals(900101L, payload.get("afterSaleId"));
        assertEquals(762005L, payload.get("orderItemId"));
        verify(orderItemMapper, never()).updateById(any(OrdOrderItem.class));
    }

    private UserAfterSaleApplyVO buildRequest() {
        final UserAfterSaleApplyVO request = new UserAfterSaleApplyVO();
        request.setOrderItemId(762005L);
        request.setAfterSaleType(1L);
        request.setApplyQty(1L);
        request.setRefundAmount(new BigDecimal("19.90"));
        request.setApplyReason("商品有问题");
        request.setIdempotentKey("AFS_APPLY_1");
        return request;
    }

    private OrdOrderItem buildItem() {
        final OrdOrderItem item = new OrdOrderItem();
        item.setId(762005L);
        item.setOrderId(761005L);
        item.setSkuId(752001L);
        item.setSupplierId(710001L);
        item.setQty(2L);
        item.setRefundedQty(0L);
        item.setSalePrice(new BigDecimal("19.90"));
        item.setFulfillStatus(60L);
        item.setAfterSaleStatus(0L);
        return item;
    }

    private OrdOrder buildOrder() {
        final OrdOrder order = new OrdOrder();
        order.setId(761005L);
        order.setOrderNo("ORD_TEST_COMPLETED");
        order.setUserId(740001L);
        order.setCityId(440100L);
        order.setStationId(720001L);
        order.setTradeStatus(50L);
        return order;
    }
}
