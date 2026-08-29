package com.mall.payment.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.dto.RefundTradeDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.vo.RefundExecuteVO;
import com.mall.common.exception.BusinessException;
import com.mall.payment.convert.PaymentConvert;
import com.mall.payment.entity.PayFundFlow;
import com.mall.payment.entity.PayRefundTrade;
import com.mall.payment.entity.PayTrade;
import com.mall.payment.mapper.PayFundFlowMapper;
import com.mall.payment.mapper.PayRefundTradeMapper;
import com.mall.payment.mapper.PayTradeMapper;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentCommandServiceImplTest {

    @Mock
    private PayTradeMapper payTradeMapper;

    @Mock
    private PayRefundTradeMapper refundTradeMapper;

    @Mock
    private PayFundFlowMapper fundFlowMapper;

    @Mock
    private PaymentConvert paymentConvert;

    private PaymentCommandServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PaymentCommandServiceImpl(payTradeMapper, refundTradeMapper, fundFlowMapper, paymentConvert);
    }

    @Test
    void callbackSuccess_updatesTradeAndCreatesFundFlow() {
        final PayTrade trade = trade(765001L, "PAY_1", 10L);
        final PaymentTradeDTO dto = new PaymentTradeDTO();
        dto.setPayNo("PAY_1");
        when(payTradeMapper.selectOne(any())).thenReturn(trade);
        when(paymentConvert.toPaymentTradeDTO(trade)).thenReturn(dto);

        final PaymentCallbackVO request = new PaymentCallbackVO();
        request.setPayNo("PAY_1");
        request.setTradeStatus(30L);
        request.setChannelTradeNo("WX_1");

        final PaymentTradeDTO result = service.handleCallback(request);

        assertEquals(30L, trade.getTradeStatus());
        assertEquals("WX_1", trade.getChannelTradeNo());
        verify(payTradeMapper).updateById(trade);
        verify(fundFlowMapper).insert(any(PayFundFlow.class));
        assertEquals(dto, result);
    }

    @Test
    void callbackDuplicateSuccess_isIdempotent() {
        final PayTrade trade = trade(765001L, "PAY_1", 30L);
        trade.setChannelTradeNo("WX_1");
        when(payTradeMapper.selectOne(any())).thenReturn(trade);
        when(paymentConvert.toPaymentTradeDTO(trade)).thenReturn(new PaymentTradeDTO());

        final PaymentCallbackVO request = new PaymentCallbackVO();
        request.setPayNo("PAY_1");
        request.setTradeStatus(30L);
        request.setChannelTradeNo("WX_1");

        service.handleCallback(request);

        verify(payTradeMapper, never()).updateById(any(PayTrade.class));
        verify(fundFlowMapper, never()).insert(any(PayFundFlow.class));
    }

    @Test
    void callbackCannotRevertSuccessfulTrade() {
        final PayTrade trade = trade(765001L, "PAY_1", 30L);
        when(payTradeMapper.selectOne(any())).thenReturn(trade);
        final PaymentCallbackVO request = new PaymentCallbackVO();
        request.setPayNo("PAY_1");
        request.setTradeStatus(40L);
        request.setChannelTradeNo("WX_FAIL");

        assertThrows(BusinessException.class, () -> service.handleCallback(request));
    }

    @Test
    void executeRefundSuccess_updatesRefundAndCreatesFundFlow() {
        final PayRefundTrade refund = refund(766001L, 10L);
        final RefundTradeDTO dto = new RefundTradeDTO();
        dto.setRefundNo("RF_1");
        when(payTradeMapper.selectOne(any())).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectList(any())).thenReturn(List.of());
        when(refundTradeMapper.selectById(766001L)).thenReturn(refund);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(dto);
        final RefundExecuteVO request = new RefundExecuteVO();
        request.setChannelRefundNo("WX_RF_1");

        final RefundTradeDTO result = service.executeRefund(766001L, request);

        assertEquals(30L, refund.getRefundStatus());
        assertEquals("WX_RF_1", refund.getChannelRefundNo());
        verify(refundTradeMapper).updateById(refund);
        verify(fundFlowMapper).insert(any(PayFundFlow.class));
        assertEquals(dto, result);
    }

    @Test
    void executeRefundRejectsAmountLessThanOrEqualToZero() {
        final PayRefundTrade refund = refund(766001L, 10L);
        refund.setRefundAmount(BigDecimal.ZERO);
        when(refundTradeMapper.selectById(766001L)).thenReturn(refund);
        assertThrows(BusinessException.class, () -> service.executeRefund(766001L, new RefundExecuteVO()));
        verify(refundTradeMapper, never()).updateById(any(PayRefundTrade.class));
    }

    @Test
    void executeRefundRejectsCumulativeAmountOverPaidAmount() {
        final PayRefundTrade refund = refund(766001L, 10L);
        refund.setRefundAmount(new BigDecimal("6.00"));
        final PayRefundTrade previous = refund(766002L, 30L);
        previous.setRefundAmount(new BigDecimal("5.00"));
        when(refundTradeMapper.selectById(766001L)).thenReturn(refund);
        when(payTradeMapper.selectOne(any())).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectList(any())).thenReturn(List.of(previous));

        assertThrows(BusinessException.class, () -> service.executeRefund(766001L, new RefundExecuteVO()));
        verify(refundTradeMapper, never()).updateById(any(PayRefundTrade.class));
    }

    private PayTrade trade(final Long id, final String payNo, final Long status) {
        final PayTrade trade = new PayTrade();
        trade.setId(id);
        trade.setPayNo(payNo);
        trade.setOrderId(761001L);
        trade.setOrderNo("ORD_1");
        trade.setPayAmount(new BigDecimal("10.00"));
        trade.setTradeStatus(status);
        return trade;
    }

    private PayRefundTrade refund(final Long id, final Long status) {
        final PayRefundTrade refund = new PayRefundTrade();
        refund.setId(id);
        refund.setRefundNo("RF_1");
        refund.setPayNo("PAY_1");
        refund.setOrderId(761001L);
        refund.setRefundAmount(new BigDecimal("10.00"));
        refund.setRefundStatus(status);
        return refund;
    }
}
