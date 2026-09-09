package com.mall.trade.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.trade.dto.OrderItemDTO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.trade.convert.TradeConvert;
import com.mall.trade.entity.OrdOrderItem;
import com.mall.trade.mapper.OrdOrderItemMapper;
import com.mall.trade.mapper.OrdOrderItemAfterSaleReservationMapper;
import com.mall.trade.mapper.OrdOrderItemRefundRecordMapper;
import com.mall.trade.entity.OrdOrderItemAfterSaleReservation;
import com.mall.trade.entity.OrdOrderItemRefundRecord;
import java.util.List;
import org.mockito.ArgumentCaptor;
import org.apache.ibatis.annotations.Update;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderItemServiceImplTest {

    @Mock
    private OrdOrderItemMapper orderItemMapper;

    @Mock
    private TradeConvert tradeConvert;

    @Mock
    private OrdOrderItemAfterSaleReservationMapper reservationMapper;

    @Mock
    private OrdOrderItemRefundRecordMapper refundRecordMapper;

    @InjectMocks
    private OrderItemServiceImpl orderItemService;

    @Test
    void pageOrderItems_success() {
        final OrdOrderItem orderItem = new OrdOrderItem();
        orderItem.setId(762001L);
        orderItem.setOrderItemNo("ITEM_TEST_WAIT_PAY");
        final OrderItemDTO orderItemDTO = new OrderItemDTO();
        orderItemDTO.setId(762001L);
        orderItemDTO.setOrderItemNo("ITEM_TEST_WAIT_PAY");
        final Page<OrdOrderItem> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(orderItem));
        when(orderItemMapper.selectPage(any(), any())).thenReturn(page);
        when(tradeConvert.toOrderItemDTO(orderItem)).thenReturn(orderItemDTO);

        final PageResult<OrderItemDTO> result = orderItemService.pageOrderItems(null);

        assertEquals(1L, result.getTotal());
        assertEquals("ITEM_TEST_WAIT_PAY", result.getList().get(0).getOrderItemNo());
    }

    @Test
    void getOrderItem_notFound_throwNotFound() {
        when(orderItemMapper.selectById(762999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> orderItemService.getOrderItem(762999L));
    }

    @Test
    void reserveAfterSaleQty_twoDifferentApplicationsCannotExceedRemainingQty() {
        when(reservationMapper.selectByAfterSaleAndOrderItemForUpdate(any(), any())).thenReturn(null);
        when(orderItemMapper.reserveAfterSaleQty(any(), any(), any())).thenReturn(1, 0);

        orderItemService.reserveAfterSaleQty(900101L, 762001L, 2L);
        assertThrows(BusinessException.class,
                () -> orderItemService.reserveAfterSaleQty(900102L, 762001L, 2L));

        verify(orderItemMapper, times(2)).reserveAfterSaleQty(
                org.mockito.ArgumentMatchers.eq(762001L), org.mockito.ArgumentMatchers.eq(2L), any());
    }

    @Test
    void reserveAfterSaleQty_createsExpiringTemporaryReservation() {
        when(reservationMapper.selectByAfterSaleAndOrderItemForUpdate(900101L, 762001L)).thenReturn(null);
        when(orderItemMapper.reserveAfterSaleQty(any(), any(), any())).thenReturn(1);

        orderItemService.reserveAfterSaleQty(900101L, 762001L, 2L);

        final ArgumentCaptor<OrdOrderItemAfterSaleReservation> captor =
                ArgumentCaptor.forClass(OrdOrderItemAfterSaleReservation.class);
        verify(reservationMapper).insert(captor.capture());
        assertEquals(10L, captor.getValue().getReservationStatus());
        assertNotNull(captor.getValue().getExpiresAt());
    }

    @Test
    void confirmAfterSaleQty_temporaryReservation_confirmsWithoutChangingAggregateQuantity() {
        final OrdOrderItemAfterSaleReservation reservation = reservation(10L);
        when(reservationMapper.selectByAfterSaleAndOrderItemForUpdate(900101L, 762001L))
                .thenReturn(reservation);
        when(reservationMapper.markConfirmed(org.mockito.ArgumentMatchers.eq(880001L), any())).thenReturn(1);

        orderItemService.confirmAfterSaleQty(900101L, 762001L, 2L);

        verify(reservationMapper).markConfirmed(org.mockito.ArgumentMatchers.eq(880001L), any());
        verify(orderItemMapper, never()).reserveAfterSaleQty(any(), any(), any());
        verify(orderItemMapper, never()).releaseAfterSaleQty(any(), any(), any());
    }

    @Test
    void confirmAfterSaleQty_expiredReservation_reacquiresQuantityExactlyOnce() {
        final OrdOrderItemAfterSaleReservation reservation = reservation(40L);
        when(reservationMapper.selectByAfterSaleAndOrderItemForUpdate(900101L, 762001L))
                .thenReturn(reservation);
        when(orderItemMapper.reserveAfterSaleQty(any(), any(), any())).thenReturn(1);
        when(reservationMapper.markConfirmedFromExpired(org.mockito.ArgumentMatchers.eq(880001L), any()))
                .thenReturn(1);

        orderItemService.confirmAfterSaleQty(900101L, 762001L, 2L);

        verify(orderItemMapper).reserveAfterSaleQty(
                org.mockito.ArgumentMatchers.eq(762001L), org.mockito.ArgumentMatchers.eq(2L), any());
        verify(reservationMapper).markConfirmedFromExpired(org.mockito.ArgumentMatchers.eq(880001L), any());
    }

    @Test
    void releaseAfterSaleQty_orderItemReleaseMisses_throwsConflict() {
        final OrdOrderItemAfterSaleReservation reservation = new OrdOrderItemAfterSaleReservation();
        reservation.setId(880001L);
        reservation.setAfterSaleId(900101L);
        reservation.setOrderItemId(762001L);
        reservation.setReservedQty(2L);
        reservation.setReservationStatus(10L);
        when(reservationMapper.selectByAfterSaleAndOrderItemForUpdate(900101L, 762001L))
                .thenReturn(reservation);
        when(reservationMapper.markReleased(org.mockito.ArgumentMatchers.eq(880001L), any())).thenReturn(1);
        when(orderItemMapper.releaseAfterSaleQty(org.mockito.ArgumentMatchers.eq(762001L),
                org.mockito.ArgumentMatchers.eq(2L), any())).thenReturn(0);

        assertThrows(BusinessException.class,
                () -> orderItemService.releaseAfterSaleQty(900101L, 762001L));

        verify(orderItemMapper).releaseAfterSaleQty(
                org.mockito.ArgumentMatchers.eq(762001L), org.mockito.ArgumentMatchers.eq(2L), any());
    }

    @Test
    void releaseAfterSaleQty_activeReservationMarkReleasedMisses_throwsConflict() {
        final OrdOrderItemAfterSaleReservation reservation = new OrdOrderItemAfterSaleReservation();
        reservation.setId(880001L);
        reservation.setAfterSaleId(900101L);
        reservation.setOrderItemId(762001L);
        reservation.setReservedQty(2L);
        reservation.setReservationStatus(10L);
        when(reservationMapper.selectByAfterSaleAndOrderItemForUpdate(900101L, 762001L))
                .thenReturn(reservation);
        when(reservationMapper.markReleased(org.mockito.ArgumentMatchers.eq(880001L), any())).thenReturn(0);

        assertThrows(BusinessException.class,
                () -> orderItemService.releaseAfterSaleQty(900101L, 762001L));

        verify(orderItemMapper, never()).releaseAfterSaleQty(any(), any(), any());
    }

    @Test
    void releaseAfterSaleQty_repeatRelease_changesAggregateOnlyOnce() {
        final OrdOrderItemAfterSaleReservation confirmed = reservation(15L);
        final OrdOrderItemAfterSaleReservation released = reservation(30L);
        when(reservationMapper.selectByAfterSaleAndOrderItemForUpdate(900101L, 762001L))
                .thenReturn(confirmed, released);
        when(reservationMapper.markReleased(org.mockito.ArgumentMatchers.eq(880001L), any())).thenReturn(1);
        when(orderItemMapper.releaseAfterSaleQty(any(), any(), any())).thenReturn(1);

        orderItemService.releaseAfterSaleQty(900101L, 762001L);
        orderItemService.releaseAfterSaleQty(900101L, 762001L);

        verify(orderItemMapper, times(1)).releaseAfterSaleQty(
                org.mockito.ArgumentMatchers.eq(762001L), org.mockito.ArgumentMatchers.eq(2L), any());
    }

    @Test
    void releaseOneExpiredAfterSaleReservation_releasesTemporaryLeaseWithoutCompensationCall() {
        final OrdOrderItemAfterSaleReservation temporary = reservation(10L);
        when(reservationMapper.selectOneExpiredForUpdate(any())).thenReturn(temporary);
        when(reservationMapper.markExpired(org.mockito.ArgumentMatchers.eq(880001L), any(), any())).thenReturn(1);
        when(orderItemMapper.releaseAfterSaleQty(any(), any(), any())).thenReturn(1);

        assertEquals(true, orderItemService.releaseOneExpiredAfterSaleReservation());

        verify(orderItemMapper).releaseAfterSaleQty(
                org.mockito.ArgumentMatchers.eq(762001L), org.mockito.ArgumentMatchers.eq(2L), any());
    }

    @Test
    void recordRefundSuccess_sameRefundNoAndOrderItemAccumulatesOnlyOnce() {
        final OrdOrderItemAfterSaleReservation reservation = new OrdOrderItemAfterSaleReservation();
        reservation.setId(880001L);
        reservation.setAfterSaleId(900101L);
        reservation.setOrderItemId(762001L);
        reservation.setReservedQty(2L);
        reservation.setReservationStatus(15L);
        final OrdOrderItemRefundRecord recorded = new OrdOrderItemRefundRecord();
        recorded.setRefundNo("RF_ORDER_ITEM_1");
        recorded.setAfterSaleId(900101L);
        recorded.setOrderItemId(762001L);
        recorded.setRefundQty(2L);
        when(refundRecordMapper.selectByRefundNoAndOrderItemId("RF_ORDER_ITEM_1", 762001L))
                .thenReturn(null, recorded);
        when(reservationMapper.selectByAfterSaleAndOrderItemForUpdate(900101L, 762001L))
                .thenReturn(reservation);
        when(orderItemMapper.consumeReservedQty(org.mockito.ArgumentMatchers.eq(762001L),
                org.mockito.ArgumentMatchers.eq(2L), any())).thenReturn(1);
        when(reservationMapper.markConsumed(org.mockito.ArgumentMatchers.eq(880001L),
                org.mockito.ArgumentMatchers.eq("RF_ORDER_ITEM_1"), any())).thenReturn(1);

        orderItemService.recordRefundSuccess(900101L, 762001L, 2L, "RF_ORDER_ITEM_1");
        orderItemService.recordRefundSuccess(900101L, 762001L, 2L, "RF_ORDER_ITEM_1");

        verify(orderItemMapper).consumeReservedQty(
                org.mockito.ArgumentMatchers.eq(762001L), org.mockito.ArgumentMatchers.eq(2L), any());
        verify(refundRecordMapper).insert(any(OrdOrderItemRefundRecord.class));
    }

    @Test
    void recordRefundSuccess_duplicateKeyWithDifferentQuantityConflicts() {
        final OrdOrderItemRefundRecord recorded = new OrdOrderItemRefundRecord();
        recorded.setRefundNo("RF_ORDER_ITEM_2");
        recorded.setAfterSaleId(900101L);
        recorded.setOrderItemId(762001L);
        recorded.setRefundQty(1L);
        when(refundRecordMapper.selectByRefundNoAndOrderItemId("RF_ORDER_ITEM_2", 762001L))
                .thenReturn(recorded);

        assertThrows(BusinessException.class,
                () -> orderItemService.recordRefundSuccess(900101L, 762001L, 2L, "RF_ORDER_ITEM_2"));

        verify(orderItemMapper, never()).consumeReservedQty(any(), any(), any());
    }

    @Test
    void reserveAndConsumeSqlUseSingleRowAtomicQuantityGuards() throws Exception {
        final String reserveSql = String.join(" ", OrdOrderItemMapper.class
                .getMethod("reserveAfterSaleQty", Long.class, Long.class, java.time.LocalDateTime.class)
                .getAnnotation(Update.class).value());
        final String consumeSql = String.join(" ", OrdOrderItemMapper.class
                .getMethod("consumeReservedQty", Long.class, Long.class, java.time.LocalDateTime.class)
                .getAnnotation(Update.class).value());

        org.junit.jupiter.api.Assertions.assertTrue(
                reserveSql.contains("#{qty} <= qty - refunded_qty - after_sale_reserved_qty"));
        org.junit.jupiter.api.Assertions.assertTrue(
                consumeSql.contains("refunded_qty + #{qty} <= qty"));
        org.junit.jupiter.api.Assertions.assertTrue(
                consumeSql.contains("after_sale_reserved_qty >= #{qty}"));
    }

    @Test
    void markConsumedSql_requiresConfirmedReservation() throws Exception {
        final String markConsumedSql = String.join(" ", OrdOrderItemAfterSaleReservationMapper.class
                .getMethod("markConsumed", Long.class, String.class, java.time.LocalDateTime.class)
                .getAnnotation(Update.class).value());

        org.junit.jupiter.api.Assertions.assertTrue(markConsumedSql.contains("reservation_status = 15"));
    }

    private OrdOrderItemAfterSaleReservation reservation(final Long status) {
        final OrdOrderItemAfterSaleReservation reservation = new OrdOrderItemAfterSaleReservation();
        reservation.setId(880001L);
        reservation.setAfterSaleId(900101L);
        reservation.setOrderItemId(762001L);
        reservation.setReservedQty(2L);
        reservation.setReservationStatus(status);
        return reservation;
    }
}
