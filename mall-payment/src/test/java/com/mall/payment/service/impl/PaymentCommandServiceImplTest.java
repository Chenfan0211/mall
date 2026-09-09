package com.mall.payment.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.dto.RefundTradeDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.vo.RefundExecuteVO;
import com.mall.api.payment.vo.RefundCreateVO;
import com.mall.common.exception.BusinessException;
import com.mall.payment.convert.PaymentConvert;
import com.mall.payment.entity.PayFundFlow;
import com.mall.payment.entity.PayRefundTrade;
import com.mall.payment.entity.PayTrade;
import com.mall.payment.mapper.PayFundFlowMapper;
import com.mall.payment.mapper.PayRefundTradeMapper;
import com.mall.payment.mapper.PayTradeMapper;
import com.mall.payment.service.OrderPaymentGateway;
import com.mall.payment.service.InventoryReleaseGateway;
import com.mall.payment.service.RefundSubmissionStateService;
import com.mall.payment.service.WechatPaymentGateway;
import com.mall.payment.service.impl.HmacPaymentChannelVerifier;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import org.mockito.ArgumentCaptor;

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

    @Mock
    private OrderPaymentGateway orderPaymentGateway;

    @Mock
    private InventoryReleaseGateway inventoryReleaseGateway;

    @Mock
    private OutboxPublisher outboxPublisher;

    @Mock
    private WechatPaymentGateway wechatPaymentGateway;

    private PaymentCommandServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PaymentCommandServiceImpl(payTradeMapper, refundTradeMapper, fundFlowMapper, paymentConvert,
                orderPaymentGateway, inventoryReleaseGateway, outboxPublisher);
        service.setTestProfile(true);
        service.setSyncMarkPaidEnabled(true);
        service.setWechatPaymentGateway(wechatPaymentGateway);
        org.mockito.Mockito.lenient().when(refundTradeMapper.updateStatusIfActive(any(), any(), any(), any(), any()))
                .thenReturn(1);
    }

    @Test
    void executeRefund_inProductionNeverSubmitsChannel() {
        service.setTestProfile(false);
        final RefundExecuteVO simulation = new RefundExecuteVO();
        simulation.setSuccess(false);
        simulation.setChannelRefundNo("FAKE");

        assertThrows(BusinessException.class, () -> service.executeRefund(766001L, simulation));

        verify(wechatPaymentGateway, never()).submitRefund(any());
    }

    @Test
    void executeRefund_inProductionDoesNotInterpretChannelProcessing() {
        service.setTestProfile(false);

        assertThrows(BusinessException.class, () -> service.executeRefund(766001L, null));

        verify(wechatPaymentGateway, never()).submitRefund(any());
    }

    @Test
    void claimRefundSubmissionAtomicallyMovesOnlyWaitStateToProcessing() {
        final PayRefundTrade refund = refund(766001L, 10L);
        when(refundTradeMapper.selectByIdForUpdate(766001L)).thenReturn(refund);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectList(any())).thenReturn(List.of());
        when(refundTradeMapper.claimWaitingForSubmission(any(), any())).thenReturn(1);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(new RefundTradeDTO());

        final RefundSubmissionStateService.SubmissionClaim claim = service.claim(766001L);

        assertTrue(claim.shouldSubmit());
        assertEquals(20L, refund.getRefundStatus());
        assertEquals("RF_1", claim.request().refundNo());
        verify(refundTradeMapper).claimWaitingForSubmission(any(), any());
    }

    @Test
    void claimRefundSubmissionReturnsProcessingWithoutReclaimingOrLockingPayment() {
        final PayRefundTrade refund = refund(766001L, 20L);
        when(refundTradeMapper.selectByIdForUpdate(766001L)).thenReturn(refund);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(new RefundTradeDTO());

        final RefundSubmissionStateService.SubmissionClaim claim = service.claim(766001L);

        assertFalse(claim.shouldSubmit());
        verify(refundTradeMapper, never()).claimWaitingForSubmission(any(), any());
        verify(payTradeMapper, never()).selectByPayNoForUpdate(any());
    }

    @Test
    void prepareRefundQueryAllowsOnlyProcessingState() {
        final PayRefundTrade refund = refund(766001L, 20L);
        final RefundTradeDTO current = new RefundTradeDTO();
        current.setRefundNo("RF_1");
        when(refundTradeMapper.selectByRefundNoForUpdate("RF_1")).thenReturn(refund);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(current);

        final RefundSubmissionStateService.RefundQueryClaim claim = service.prepareQuery("RF_1");

        assertTrue(claim.shouldQuery());
        assertEquals(766001L, claim.refundId());
        assertEquals(current, claim.current());
    }

    @Test
    void prepareRefundQueryReturnsTerminalStateWithoutChannelLookup() {
        final PayRefundTrade refund = refund(766001L, 30L);
        final RefundTradeDTO current = new RefundTradeDTO();
        when(refundTradeMapper.selectByRefundNoForUpdate("RF_1")).thenReturn(refund);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(current);

        final RefundSubmissionStateService.RefundQueryClaim claim = service.prepareQuery("RF_1");

        assertFalse(claim.shouldQuery());
        assertEquals(current, claim.current());
    }

    @Test
    void prepareRefundQueryRejectsWaitingState() {
        when(refundTradeMapper.selectByRefundNoForUpdate("RF_1"))
                .thenReturn(refund(766001L, 10L));

        assertThrows(BusinessException.class, () -> service.prepareQuery("RF_1"));
    }

    @Test
    void applyRefundSuccessAndDuplicateResultWriteOneFlowAndOneOutbox() {
        final PayRefundTrade refund = refund(766001L, 20L);
        refund.setAfterSaleId(900002L);
        when(refundTradeMapper.selectByIdForUpdate(766001L)).thenReturn(refund);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(new RefundTradeDTO());
        final WechatPaymentGateway.RefundSubmission success =
                WechatPaymentGateway.RefundSubmission.success("WX_RF_1");

        service.applyResult(766001L, success);
        service.applyResult(766001L, success);

        verify(fundFlowMapper, times(1)).insert(any(PayFundFlow.class));
        verify(outboxPublisher, times(1)).enqueue(org.mockito.ArgumentMatchers.argThat(event ->
                "REFUND_SUCCESS".equals(event.getEventType())));
    }

    @Test
    void applyRefundProcessingKeepsRefundQueryableWithoutSuccessSideEffects() {
        final PayRefundTrade refund = refund(766001L, 20L);
        when(refundTradeMapper.selectByIdForUpdate(766001L)).thenReturn(refund);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(new RefundTradeDTO());

        service.applyResult(766001L,
                WechatPaymentGateway.RefundSubmission.processing("WX_PROCESSING"));

        assertEquals(20L, refund.getRefundStatus());
        assertEquals("WX_PROCESSING", refund.getChannelRefundNo());
        verify(fundFlowMapper, never()).insert(any(PayFundFlow.class));
        verify(outboxPublisher, never()).enqueue(any(EventEnvelope.class));
    }

    @Test
    void applyRefundFailedUsesSameStateTransitionWithoutSuccessSideEffects() {
        final PayRefundTrade refund = refund(766001L, 20L);
        when(refundTradeMapper.selectByIdForUpdate(766001L)).thenReturn(refund);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(new RefundTradeDTO());

        service.applyResult(766001L,
                WechatPaymentGateway.RefundSubmission.failed("WX_CLOSED"));

        assertEquals(40L, refund.getRefundStatus());
        assertEquals("WX_CLOSED", refund.getFailReason());
        verify(fundFlowMapper, never()).insert(any(PayFundFlow.class));
        verify(outboxPublisher, never()).enqueue(any(EventEnvelope.class));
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
        verify(orderPaymentGateway).markPaid("ORD_1", "PAY_1", "PAY_CALLBACK_PAY_1");
        final ArgumentCaptor<EventEnvelope> paymentEvent = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(paymentEvent.capture());
        assertEquals("PAYMENT_SUCCESS", paymentEvent.getValue().getEventType());
        assertEquals(dto, result);
    }

    @Test
    void callbackWithoutExplicitTestProfile_isRejectedByDefault() {
        service.setTestProfile(false);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1"))
                .thenReturn(trade(765001L, "PAY_1", 10L));

        final PaymentCallbackVO request = new PaymentCallbackVO();
        request.setPayNo("PAY_1");
        request.setTradeStatus(30L);
        request.setChannelTradeNo("WX_1");

        assertThrows(BusinessException.class, () -> service.handleCallback(request));
        verify(payTradeMapper, never()).updateById(any(PayTrade.class));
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
    void cancelUsesLockedTradeLookupAndPublishesInventoryReleaseRequest() {
        final PayTrade trade = trade(765001L, "PAY_1", 10L);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade);
        when(paymentConvert.toPaymentTradeDTO(trade)).thenReturn(new PaymentTradeDTO());
        when(payTradeMapper.selectInventoryItemsByOrderId(761001L)).thenReturn(java.util.List.of(
                java.util.Map.of("periodId", 101L, "skuId", 9L, "quantity", 2L)));

        service.cancel("PAY_1", "cancel-key");

        verify(payTradeMapper).selectByPayNoForUpdate("PAY_1");
        verify(payTradeMapper, never()).selectOne(any());
        verify(inventoryReleaseGateway, never()).release("ORD_1", 0L, "PAY-CANCEL-PAY_1");
        final org.mockito.ArgumentCaptor<EventEnvelope> event =
                org.mockito.ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(event.capture());
        @SuppressWarnings("unchecked")
        final java.util.Map<String, Object> payload =
                (java.util.Map<String, Object>) event.getValue().getPayload();
        assertEquals(java.util.List.of(java.util.Map.of(
                "periodId", 101L, "skuId", 9L, "quantity", 2L)), payload.get("items"));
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
    void productionCallbackDoesNotFallbackToUnlockedTradeLookup() {
        service.setTestProfile(false);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(null);

        final PaymentCallbackVO request = new PaymentCallbackVO();
        request.setPayNo("PAY_1");
        request.setTradeStatus(30L);
        request.setChannelTradeNo("WX_1");

        assertThrows(BusinessException.class, () -> service.handleVerifiedCallback(request));
        verify(payTradeMapper, never()).selectOne(any());
    }

    @Test
    void callbackWithSignatureRequired_rejectsMissingSignature() {
        service.setCallbackSecurity(true, true, new HmacPaymentChannelVerifier("unit-secret", 300));
        final PaymentCallbackVO request = callback(Instant.now().getEpochSecond());
        when(payTradeMapper.selectOne(any())).thenReturn(trade(765001L, "PAY_1", 10L));

        assertThrows(BusinessException.class, () -> service.handleCallback(request));
        verify(payTradeMapper, never()).updateById(any(PayTrade.class));
    }

    @Test
    void callbackWithSignatureRequired_rejectsExpiredTimestamp() {
        final HmacPaymentChannelVerifier verifier = new HmacPaymentChannelVerifier("unit-secret", 300);
        service.setCallbackSecurity(true, true, verifier);
        final PaymentCallbackVO request = callback(Instant.now().minusSeconds(301).getEpochSecond());
        request.setSignature(verifier.sign(request));
        when(payTradeMapper.selectOne(any())).thenReturn(trade(765001L, "PAY_1", 10L));

        assertThrows(BusinessException.class, () -> service.handleCallback(request));
        verify(payTradeMapper, never()).updateById(any(PayTrade.class));
    }

    @Test
    void callbackWithSignatureRequired_rejectsFutureTimestamp() {
        final HmacPaymentChannelVerifier verifier = new HmacPaymentChannelVerifier("unit-secret", 300);
        service.setCallbackSecurity(true, true, verifier);
        final PaymentCallbackVO request = callback(Instant.now().plusSeconds(1).getEpochSecond());
        request.setSignature(verifier.sign(request));
        when(payTradeMapper.selectOne(any())).thenReturn(trade(765001L, "PAY_1", 10L));

        assertThrows(BusinessException.class, () -> service.handleCallback(request));
        verify(payTradeMapper, never()).updateById(any(PayTrade.class));
    }

    private PaymentCallbackVO callback(final long timestamp) {
        final PaymentCallbackVO request = new PaymentCallbackVO();
        request.setPayNo("PAY_1");
        request.setTradeStatus(30L);
        request.setChannelTradeNo("WX_1");
        request.setPayAmount(new BigDecimal("10.00"));
        request.setTimestamp(timestamp);
        request.setNonce("nonce-1");
        return request;
    }

    @Test
    void executeRefundSuccess_updatesRefundAndCreatesFundFlow() {
        final PayRefundTrade refund = refund(766001L, 10L);
        refund.setAfterSaleId(900002L);
        refund.setOrderItemId(900003L);
        refund.setRefundQty(2L);
        final RefundTradeDTO dto = new RefundTradeDTO();
        dto.setRefundNo("RF_1");
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectList(any())).thenReturn(List.of());
        when(refundTradeMapper.selectById(766001L)).thenReturn(refund);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(dto);
        final RefundExecuteVO request = new RefundExecuteVO();
        request.setChannelRefundNo("WX_RF_1");

        final RefundTradeDTO result = service.executeRefund(766001L, request);

        assertEquals(30L, refund.getRefundStatus());
        assertEquals("WX_RF_1", refund.getChannelRefundNo());
        verify(refundTradeMapper).updateStatusIfActive(any(), any(), any(), any(), any());
        verify(fundFlowMapper).insert(any(PayFundFlow.class));
        assertEquals(dto, result);
    }

    @Test
    void executeRefund_productionProfileRejectsSimulatedChannelResult() {
        service.setTestProfile(false);
        final RefundExecuteVO request = new RefundExecuteVO();
        request.setSuccess(true);
        request.setChannelRefundNo("RF-WX-1");

        assertThrows(BusinessException.class, () -> service.executeRefund(766001L, request));
    }

    @Test
    void executeRefundSuccess_publishesRefundQuantityAndAmount() {
        final PayRefundTrade refund = refund(766001L, 10L);
        refund.setAfterSaleId(900002L);
        refund.setOrderItemId(900003L);
        refund.setRefundQty(2L);
        final RefundTradeDTO dto = new RefundTradeDTO();
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectList(any())).thenReturn(List.of());
        when(refundTradeMapper.selectById(766001L)).thenReturn(refund);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(dto);
        final RefundExecuteVO request = new RefundExecuteVO();
        request.setChannelRefundNo("WX_RF_1");

        service.executeRefund(766001L, request);

        final ArgumentCaptor<EventEnvelope> event = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(event.capture());
        final java.util.Map<?, ?> payload = (java.util.Map<?, ?>) event.getValue().getPayload();
        assertEquals(900002L, payload.get("afterSaleId"));
        assertEquals(900003L, payload.get("orderItemId"));
        assertEquals(2L, payload.get("refundQty"));
        assertEquals("RF_1", payload.get("refundNo"));
        assertEquals(new BigDecimal("10.00"), payload.get("refundAmount"));
    }

    @Test
    void executeRefundFailure_keepsReservationActiveAndDoesNotPublishSuccess() {
        final PayRefundTrade refund = refund(766001L, 10L);
        refund.setAfterSaleId(900002L);
        refund.setOrderItemId(900003L);
        refund.setRefundQty(2L);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectList(any())).thenReturn(List.of());
        when(refundTradeMapper.selectById(766001L)).thenReturn(refund);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(new RefundTradeDTO());
        final RefundExecuteVO request = new RefundExecuteVO();
        request.setSuccess(false);
        request.setFailReason("channel unavailable");

        service.executeRefund(766001L, request);

        verify(outboxPublisher, never()).enqueue(any(EventEnvelope.class));
    }

    @Test
    void executeRefundRejectsAmountLessThanOrEqualToZero() {
        final PayRefundTrade refund = refund(766001L, 10L);
        refund.setRefundAmount(BigDecimal.ZERO);
        when(refundTradeMapper.selectById(766001L)).thenReturn(refund);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade(765001L, "PAY_1", 30L));
        assertThrows(BusinessException.class, () -> service.executeRefund(766001L, new RefundExecuteVO()));
        verify(refundTradeMapper, never()).updateStatusIfActive(any(), any(), any(), any(), any());
    }

    @Test
    void executeRefundRejectsCumulativeAmountOverPaidAmount() {
        final PayRefundTrade refund = refund(766001L, 10L);
        refund.setRefundAmount(new BigDecimal("6.00"));
        final PayRefundTrade previous = refund(766002L, 30L);
        previous.setRefundAmount(new BigDecimal("5.00"));
        when(refundTradeMapper.selectById(766001L)).thenReturn(refund);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectList(any())).thenReturn(List.of(previous));

        assertThrows(BusinessException.class, () -> service.executeRefund(766001L, new RefundExecuteVO()));
        verify(refundTradeMapper, never()).updateStatusIfActive(any(), any(), any(), any(), any());
    }

    @Test
    void createRefundRejectsCumulativeAmountOverPaidAmount() {
        final PayTrade trade = new PayTrade();
        trade.setPayNo("PAY_CREATE");
        trade.setOrderId(900001L);
        trade.setPayAmount(new BigDecimal("10"));
        trade.setTradeStatus(30L);
        when(payTradeMapper.selectByOrderIdForUpdate(900001L)).thenReturn(trade);
        final PayRefundTrade previous = refund(766002L, 30L);
        previous.setPayNo("PAY_CREATE");
        previous.setRefundAmount(new BigDecimal("10"));
        when(refundTradeMapper.selectList(any())).thenReturn(List.of(previous));

        final RefundCreateVO request = new RefundCreateVO();
        request.setOrderId(900001L);
        request.setAfterSaleId(900002L);
        request.setOrderItemId(900003L);
        request.setRefundQty(1L);
        request.setRefundAmount(new BigDecimal("1"));
        request.setIdempotentKey("REFUND_CREATE_1");
        assertThrows(BusinessException.class, () -> service.createRefund(request));
        verify(refundTradeMapper, never()).insert(any(PayRefundTrade.class));
    }

    @Test
    void executeRefundClaimsRefundStateConditionallyBeforeWritingRefundFlow() {
        final PayRefundTrade refund = refund(766001L, 10L);
        final RefundTradeDTO dto = new RefundTradeDTO();
        dto.setRefundNo("RF_1");
        when(refundTradeMapper.selectById(766001L)).thenReturn(refund);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectList(any())).thenReturn(List.of());
        when(refundTradeMapper.updateStatusIfActive(any(), any(), any(), any(), any())).thenReturn(1);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(dto);
        final RefundExecuteVO request = new RefundExecuteVO();
        request.setChannelRefundNo("WX_RF_1");

        assertEquals(dto, service.executeRefund(766001L, request));

        verify(refundTradeMapper).updateStatusIfActive(any(), any(), any(), any(), any());
        verify(fundFlowMapper).insert(any(PayFundFlow.class));
    }

    @Test
    void executeRefundReturnsFinalStateWhenAnotherRequestAlreadyClaimsIt() {
        final PayRefundTrade pending = refund(766001L, 10L);
        final PayRefundTrade completed = refund(766001L, 30L);
        final RefundTradeDTO completedDto = new RefundTradeDTO();
        completedDto.setRefundNo("RF_1");
        when(refundTradeMapper.selectById(766001L)).thenReturn(pending, pending, completed);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectList(any())).thenReturn(List.of());
        when(refundTradeMapper.updateStatusIfActive(any(), any(), any(), any(), any())).thenReturn(0);
        when(paymentConvert.toRefundTradeDTO(completed)).thenReturn(completedDto);
        final RefundExecuteVO request = new RefundExecuteVO();
        request.setChannelRefundNo("WX_RF_1");

        assertEquals(completedDto, service.executeRefund(766001L, request));

        verify(fundFlowMapper, never()).insert(any(PayFundFlow.class));
        verify(refundTradeMapper).updateStatusIfActive(any(), any(), any(), any(), any());
    }

    @Test
    void executeRefundRejectsFailedRefundUntilRetryMovesItBackToActiveState() {
        final PayRefundTrade failed = refund(766001L, 40L);
        when(refundTradeMapper.selectById(766001L)).thenReturn(failed);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade(765001L, "PAY_1", 30L));
        final RefundExecuteVO request = new RefundExecuteVO();
        request.setChannelRefundNo("WX_RF_1");

        assertThrows(BusinessException.class, () -> service.executeRefund(766001L, request));

        verify(refundTradeMapper, never()).updateStatusIfActive(any(), any(), any(), any(), any());
    }

    @Test
    void createRefundLocksSuccessfulPaymentBeforeCalculatingReservedAmount() {
        final PayTrade trade = trade(765001L, "PAY_1", 30L);
        when(payTradeMapper.selectByOrderIdForUpdate(761001L)).thenReturn(trade);
        when(refundTradeMapper.selectOne(any())).thenReturn(null);
        when(refundTradeMapper.selectList(any())).thenReturn(List.of());
        when(paymentConvert.toRefundTradeDTO(any(PayRefundTrade.class))).thenReturn(new RefundTradeDTO());
        final RefundCreateVO request = new RefundCreateVO();
        request.setOrderId(761001L);
        request.setAfterSaleId(900002L);
        request.setOrderItemId(761002L);
        request.setRefundQty(1L);
        request.setRefundAmount(new BigDecimal("5.00"));
        request.setIdempotentKey("RF_LOCK_CREATE_1");

        service.createRefund(request);

        verify(payTradeMapper).selectByOrderIdForUpdate(761001L);
        verify(refundTradeMapper).insert(any(PayRefundTrade.class));
    }

    @Test
    void createRefund_reusesExistingBusinessRefundWhenRequestKeyChanges() {
        final PayRefundTrade existing = refund(766009L, 10L);
        existing.setAfterSaleId(900009L);
        existing.setOrderItemId(761002L);
        existing.setRefundAmount(new BigDecimal("5.00"));
        final RefundTradeDTO expected = new RefundTradeDTO();
        expected.setRefundNo("RF_EXISTING");
        when(payTradeMapper.selectByOrderIdForUpdate(761001L)).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectByAfterSaleIdAndOrderItemIdForUpdate(900009L, 761002L))
                .thenReturn(existing);
        when(paymentConvert.toRefundTradeDTO(existing)).thenReturn(expected);
        final RefundCreateVO request = new RefundCreateVO();
        request.setOrderId(761001L);
        request.setAfterSaleId(900009L);
        request.setOrderItemId(761002L);
        request.setRefundQty(1L);
        request.setRefundAmount(new BigDecimal("5.00"));
        request.setIdempotentKey("RF_DIFFERENT_REQUEST_KEY");

        assertEquals(expected, service.createRefund(request));

        verify(refundTradeMapper, never()).insert(any(PayRefundTrade.class));
        verify(payTradeMapper).selectByOrderIdForUpdate(761001L);
    }

    @Test
    void createRefund_rejectsMissingAfterSaleBusinessKey() {
        final RefundCreateVO request = new RefundCreateVO();
        request.setOrderId(761001L);
        request.setOrderItemId(761002L);
        request.setRefundQty(1L);
        request.setRefundAmount(new BigDecimal("5.00"));
        request.setIdempotentKey("RF_MISSING_AFTER_SALE");

        assertThrows(BusinessException.class, () -> service.createRefund(request));

        verify(refundTradeMapper, never()).insert(any(PayRefundTrade.class));
    }

    @Test
    void createRefund_duplicateBusinessKeyReturnsConcurrentRefund() {
        final PayRefundTrade concurrent = refund(766010L, 10L);
        concurrent.setAfterSaleId(900010L);
        concurrent.setOrderItemId(761002L);
        concurrent.setRefundAmount(new BigDecimal("5.00"));
        final RefundTradeDTO expected = new RefundTradeDTO();
        expected.setRefundNo("RF_CONCURRENT");
        when(payTradeMapper.selectByOrderIdForUpdate(761001L)).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectByAfterSaleIdAndOrderItemIdForUpdate(900010L, 761002L))
                .thenReturn(null, concurrent);
        when(refundTradeMapper.selectList(any())).thenReturn(List.of());
        when(refundTradeMapper.insert(any(PayRefundTrade.class)))
                .thenThrow(new org.springframework.dao.DuplicateKeyException("uk_pay_refund_after_sale_item"));
        when(paymentConvert.toRefundTradeDTO(concurrent)).thenReturn(expected);
        final RefundCreateVO request = new RefundCreateVO();
        request.setOrderId(761001L);
        request.setAfterSaleId(900010L);
        request.setOrderItemId(761002L);
        request.setRefundQty(1L);
        request.setRefundAmount(new BigDecimal("5.00"));
        request.setIdempotentKey("RF_CONCURRENT_REQUEST");

        assertEquals(expected, service.createRefund(request));
    }

    @ParameterizedTest
    @ValueSource(strings = {"orderId", "afterSaleId", "orderItemId", "refundQty", "refundAmount"})
    void createRefund_idempotencyHitRejectsAnyFingerprintMismatch(final String mismatch) {
        final RefundCreateVO request = refundRequest("RF_FINGERPRINT_FIRST");
        final PayRefundTrade existing = matchingRefund(request);
        mismatch(existing, mismatch);
        when(refundTradeMapper.selectOne(any())).thenReturn(existing);

        assertThrows(BusinessException.class, () -> service.createRefund(request));

        verify(payTradeMapper, never()).selectByOrderIdForUpdate(any());
        verify(refundTradeMapper, never()).insert(any(PayRefundTrade.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"orderId", "afterSaleId", "orderItemId", "refundQty", "refundAmount"})
    void createRefund_duplicateKeyIdempotencyRereadRejectsAnyFingerprintMismatch(final String mismatch) {
        final RefundCreateVO request = refundRequest("RF_FINGERPRINT_DUPLICATE");
        final PayRefundTrade concurrent = matchingRefund(request);
        mismatch(concurrent, mismatch);
        when(refundTradeMapper.selectOne(any())).thenReturn(null);
        when(payTradeMapper.selectByOrderIdForUpdate(request.getOrderId()))
                .thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectByIdempotentKeyForUpdate(request.getIdempotentKey()))
                .thenReturn((PayRefundTrade) null, concurrent);
        when(refundTradeMapper.selectByAfterSaleIdAndOrderItemIdForUpdate(
                request.getAfterSaleId(), request.getOrderItemId()))
                .thenReturn((PayRefundTrade) null, (PayRefundTrade) null);
        when(refundTradeMapper.selectList(any())).thenReturn(List.of());
        when(refundTradeMapper.insert(any(PayRefundTrade.class)))
                .thenThrow(new org.springframework.dao.DuplicateKeyException("uk_pay_refund_idempotent"));

        assertThrows(BusinessException.class, () -> service.createRefund(request));
    }

    @Test
    void retryRefund_reusesFailedRefundAndChangesOnlyItsIdempotencyKey() {
        final PayRefundTrade refund = refund(766003L, 40L);
        refund.setAfterSaleId(900002L);
        when(refundTradeMapper.selectOne(any())).thenReturn(refund, (PayRefundTrade) null);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectById(766003L)).thenReturn(refund);
        when(refundTradeMapper.updateFailedStatusToWait(any(), any(), any())).thenReturn(1);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(new RefundTradeDTO());

        final RefundTradeDTO result = service.retryRefund(900002L, "REFUND_RETRY_1");

        assertEquals(10L, refund.getRefundStatus());
        assertEquals("REFUND_RETRY_1", refund.getIdempotentKey());
        verify(refundTradeMapper).updateFailedStatusToWait(any(), any(), any());
        verify(refundTradeMapper, never()).insert(any(PayRefundTrade.class));
    }

    @Test
    void retryRefund_reopensOriginalRefundAndPublishesSubmissionRequest() {
        final PayRefundTrade refund = refund(766003L, 40L);
        refund.setAfterSaleId(900002L);
        when(refundTradeMapper.selectOne(any())).thenReturn(refund, (PayRefundTrade) null);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectById(766003L)).thenReturn(refund);
        when(refundTradeMapper.updateFailedStatusToWait(any(), any(), any())).thenReturn(1);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(new RefundTradeDTO());

        service.retryRefund(900002L, "REFUND_RETRY_EVENT_1");

        verify(outboxPublisher).enqueue(org.mockito.ArgumentMatchers.argThat(event ->
                "REFUND_REQUESTED".equals(event.getEventType())
                        && "RF_1".equals(event.getBizKey())
                        && event.getPayload() instanceof java.util.Map<?, ?> payload
                        && "REFUND_RETRY_EVENT_1".equals(payload.get("idempotentKey"))));
    }

    @Test
    void retryRefundLocksPaymentAndClaimsOnlyFailedRefundBeforeReopeningIt() {
        final PayRefundTrade failed = refund(766003L, 40L);
        failed.setAfterSaleId(900002L);
        final RefundTradeDTO dto = new RefundTradeDTO();
        when(refundTradeMapper.selectOne(any())).thenReturn(failed, (PayRefundTrade) null);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectById(766003L)).thenReturn(failed);
        when(refundTradeMapper.updateFailedStatusToWait(any(), any(), any())).thenReturn(1);
        when(paymentConvert.toRefundTradeDTO(failed)).thenReturn(dto);

        assertEquals(dto, service.retryRefund(900002L, "REFUND_RETRY_LOCK_1"));

        verify(payTradeMapper).selectByPayNoForUpdate("PAY_1");
        verify(refundTradeMapper).updateFailedStatusToWait(any(), any(), any());
        verify(refundTradeMapper, never()).updateById(any(PayRefundTrade.class));
    }

    @Test
    void retryRefundReturnsSuccessWhenFailedStateClaimLosesToRefundExecution() {
        final PayRefundTrade failed = refund(766003L, 40L);
        failed.setAfterSaleId(900002L);
        final PayRefundTrade succeeded = refund(766003L, 30L);
        succeeded.setAfterSaleId(900002L);
        final RefundTradeDTO successDto = new RefundTradeDTO();
        when(refundTradeMapper.selectOne(any())).thenReturn(failed, (PayRefundTrade) null);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade(765001L, "PAY_1", 30L));
        when(refundTradeMapper.selectById(766003L)).thenReturn(failed, succeeded);
        when(refundTradeMapper.updateFailedStatusToWait(any(), any(), any())).thenReturn(0);
        when(paymentConvert.toRefundTradeDTO(succeeded)).thenReturn(successDto);

        assertEquals(successDto, service.retryRefund(900002L, "REFUND_RETRY_LOST_1"));

        verify(refundTradeMapper).updateFailedStatusToWait(any(), any(), any());
        verify(refundTradeMapper, never()).updateById(any(PayRefundTrade.class));
    }

    @Test
    void refundCallbackRejectsMismatchedAmountBeforeTerminalTransition() {
        final PayRefundTrade refund = refund(766004L, 10L);
        when(refundTradeMapper.selectByRefundNoForUpdate("RF_1")).thenReturn(refund);
        when(payTradeMapper.selectByPayNoForUpdate("PAY_1")).thenReturn(trade(765004L, "PAY_1", 30L));
        assertThrows(BusinessException.class, () -> service.handleRefundCallback(
                "RF_1", "WX_RF_1", true, null, "PAY_1", new BigDecimal("9.99"), "CNY"));
        verify(refundTradeMapper, never()).updateStatusIfActive(any(), any(), any(), any(), any());
    }

    @Test
    void closeForOrderTimeout_closesPendingPaymentWithoutPublishingInventoryRelease() {
        final PayTrade pending = trade(765010L, "PAY_TIMEOUT", 10L);
        pending.setOrderNo("ORD_TIMEOUT");
        when(payTradeMapper.selectByOrderNoForUpdate("ORD_TIMEOUT")).thenReturn(pending);

        service.closeForOrderTimeout("ORD_TIMEOUT");

        assertEquals(50L, pending.getTradeStatus());
        verify(payTradeMapper).updateById(pending);
        verify(outboxPublisher, never()).enqueue(any(EventEnvelope.class));
    }

    @Test
    void closeForOrderTimeout_withoutPaymentTradeIsIdempotentNoOp() {
        when(payTradeMapper.selectByOrderNoForUpdate("ORD_WITHOUT_PAY")).thenReturn(null);

        service.closeForOrderTimeout("ORD_WITHOUT_PAY");

        verify(payTradeMapper, never()).updateById(any(PayTrade.class));
    }

    @Test
    void closeForOrderTimeout_rejectsSuccessfulPayment() {
        final PayTrade succeeded = trade(765011L, "PAY_SUCCESS", 30L);
        succeeded.setOrderNo("ORD_SUCCESS");
        when(payTradeMapper.selectByOrderNoForUpdate("ORD_SUCCESS")).thenReturn(succeeded);

        assertThrows(BusinessException.class, () -> service.closeForOrderTimeout("ORD_SUCCESS"));

        verify(payTradeMapper, never()).updateById(any(PayTrade.class));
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
        refund.setOrderItemId(761002L);
        refund.setRefundQty(1L);
        refund.setRefundAmount(new BigDecimal("10.00"));
        refund.setRefundStatus(status);
        return refund;
    }

    private RefundCreateVO refundRequest(final String idempotentKey) {
        final RefundCreateVO request = new RefundCreateVO();
        request.setOrderId(761001L);
        request.setAfterSaleId(900002L);
        request.setOrderItemId(761002L);
        request.setRefundQty(2L);
        request.setRefundAmount(new BigDecimal("5.00"));
        request.setIdempotentKey(idempotentKey);
        return request;
    }

    private PayRefundTrade matchingRefund(final RefundCreateVO request) {
        final PayRefundTrade refund = refund(766099L, 10L);
        refund.setOrderId(request.getOrderId());
        refund.setAfterSaleId(request.getAfterSaleId());
        refund.setOrderItemId(request.getOrderItemId());
        refund.setRefundQty(request.getRefundQty());
        refund.setRefundAmount(request.getRefundAmount());
        refund.setIdempotentKey(request.getIdempotentKey());
        return refund;
    }

    private void mismatch(final PayRefundTrade refund, final String field) {
        switch (field) {
            case "orderId" -> refund.setOrderId(761999L);
            case "afterSaleId" -> refund.setAfterSaleId(900999L);
            case "orderItemId" -> refund.setOrderItemId(762999L);
            case "refundQty" -> refund.setRefundQty(3L);
            case "refundAmount" -> refund.setRefundAmount(new BigDecimal("5.01"));
            default -> throw new IllegalArgumentException(field);
        }
    }
}
