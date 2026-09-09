package com.mall.aftersale.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.aftersale.convert.AfterSaleConvert;
import com.mall.aftersale.entity.AfsAfterSale;
import com.mall.aftersale.entity.AfsAfterSaleItem;
import com.mall.aftersale.entity.AfsAuditLog;
import com.mall.aftersale.mapper.AfsAfterSaleMapper;
import com.mall.aftersale.mapper.AfsAfterSaleItemMapper;
import com.mall.aftersale.mapper.AfsAuditLogMapper;
import com.mall.api.aftersale.dto.AfterSaleDTO;
import com.mall.common.exception.BusinessException;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.page.PageResult;
import com.mall.common.security.MallLoginUser;
import com.mall.aftersale.service.PaymentRefundGateway;
import com.mall.api.aftersale.vo.AfterSaleRefundVO;
import com.mall.api.aftersale.vo.AfterSaleReservationReceiptVO;
import java.math.BigDecimal;
import java.util.List;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class AfterSaleServiceImplTest {

    @Mock
    private AfsAfterSaleMapper afterSaleMapper;

    @Mock
    private AfsAfterSaleItemMapper afterSaleItemMapper;

    @Mock
    private AfsAuditLogMapper auditLogMapper;

    @Mock
    private AfterSaleConvert afterSaleConvert;

    @Mock
    private PaymentRefundGateway paymentRefundGateway;

    @Mock
    private OutboxPublisher outboxPublisher;

    @InjectMocks
    private AfterSaleServiceImpl afterSaleService;

    @BeforeEach
    void setUp() {
        final MallLoginUser loginUser = new MallLoginUser(700005L, "tester", "admin");
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                loginUser,
                null,
                List.of(new SimpleGrantedAuthority("aftersale:audit"))));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void pageAfterSales_success() {
        final AfsAfterSale afterSale = new AfsAfterSale();
        afterSale.setId(767001L);
        afterSale.setAfterSaleNo("AFS_TEST_WAIT_AUDIT");
        final AfterSaleDTO afterSaleDTO = new AfterSaleDTO();
        afterSaleDTO.setId(767001L);
        afterSaleDTO.setAfterSaleNo("AFS_TEST_WAIT_AUDIT");
        final Page<AfsAfterSale> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(afterSale));
        when(afterSaleMapper.selectPage(any(), any())).thenReturn(page);
        when(afterSaleConvert.toAfterSaleDTO(afterSale)).thenReturn(afterSaleDTO);

        final PageResult<AfterSaleDTO> result = afterSaleService.pageAfterSales(null);

        assertEquals(1L, result.getTotal());
        assertEquals("AFS_TEST_WAIT_AUDIT", result.getList().get(0).getAfterSaleNo());
    }

    @Test
    void getAfterSale_notFound_throwNotFound() {
        when(afterSaleMapper.selectById(767999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> afterSaleService.getAfterSale(767999L));
    }

    @Test
    void approveAfterSale_waitAudit_shouldSetApprovedQtyAndWriteAuditLog() {
        final AfsAfterSale afterSale = new AfsAfterSale();
        afterSale.setId(767001L);
        afterSale.setAfterSaleNo("AFS_TEST_WAIT_AUDIT");
        afterSale.setAfterSaleType(1L);
        afterSale.setStatus(10L);
        afterSale.setReservationConfirmStatus(20L);
        final AfsAfterSaleItem firstItem = buildItem(767101L, 1L, 0L);
        final AfsAfterSaleItem secondItem = buildItem(767102L, 2L, 0L);
        final AfterSaleDTO afterSaleDTO = new AfterSaleDTO();
        afterSaleDTO.setId(767001L);
        afterSaleDTO.setAfterSaleNo("AFS_TEST_WAIT_AUDIT");
        when(afterSaleMapper.selectById(767001L)).thenReturn(afterSale);
        when(afterSaleMapper.compareAndSetStatus(org.mockito.ArgumentMatchers.eq(767001L), org.mockito.ArgumentMatchers.eq(10L),
                org.mockito.ArgumentMatchers.eq(30L), org.mockito.ArgumentMatchers.any()))
                .thenReturn(1);
        when(afterSaleItemMapper.selectList(any())).thenReturn(List.of(firstItem, secondItem));
        when(afterSaleConvert.toAfterSaleDTO(afterSale)).thenReturn(afterSaleDTO);

        final AfterSaleDTO result = afterSaleService.approveAfterSale(767001L);

        assertEquals("AFS_TEST_WAIT_AUDIT", result.getAfterSaleNo());
        assertEquals(30L, afterSale.getStatus());
        assertEquals(1L, firstItem.getApprovedQty());
        assertEquals(2L, secondItem.getApprovedQty());
        verify(afterSaleMapper).compareAndSetStatus(org.mockito.ArgumentMatchers.eq(767001L), org.mockito.ArgumentMatchers.eq(10L),
                org.mockito.ArgumentMatchers.eq(30L), org.mockito.ArgumentMatchers.any());
        verify(afterSaleMapper, never()).updateById(afterSale);
        verify(afterSaleItemMapper).updateById(firstItem);
        verify(afterSaleItemMapper).updateById(secondItem);
        final ArgumentCaptor<AfsAuditLog> logCaptor = ArgumentCaptor.forClass(AfsAuditLog.class);
        verify(auditLogMapper).insert(logCaptor.capture());
        assertEquals(1L, logCaptor.getValue().getAuditAction());
        assertEquals(10L, logCaptor.getValue().getBeforeStatus());
        assertEquals(30L, logCaptor.getValue().getAfterStatus());
        assertEquals(700005L, logCaptor.getValue().getAuditAccountId());
        assertEquals("审核通过", logCaptor.getValue().getAuditReason());
        final ArgumentCaptor<EventEnvelope> eventCaptor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(eventCaptor.capture());
        assertEquals("AFTERSALE_APPROVED", eventCaptor.getValue().getEventType());
    }

    @Test
    void rejectAfterSale_waitAudit_shouldResetApprovedQtyAndWriteAuditLog() {
        final AfsAfterSale afterSale = new AfsAfterSale();
        afterSale.setId(767006L);
        afterSale.setAfterSaleNo("AFS_TEST_REJECT");
        afterSale.setAfterSaleType(2L);
        afterSale.setStatus(10L);
        afterSale.setReservationConfirmStatus(20L);
        final AfsAfterSaleItem item = buildItem(767201L, 3L, 2L);
        final AfterSaleDTO afterSaleDTO = new AfterSaleDTO();
        afterSaleDTO.setId(767006L);
        afterSaleDTO.setAfterSaleNo("AFS_TEST_REJECT");
        when(afterSaleMapper.selectById(767006L)).thenReturn(afterSale);
        when(afterSaleMapper.compareAndSetStatus(org.mockito.ArgumentMatchers.eq(767006L), org.mockito.ArgumentMatchers.eq(10L),
                org.mockito.ArgumentMatchers.eq(60L), org.mockito.ArgumentMatchers.any()))
                .thenReturn(1);
        when(afterSaleItemMapper.selectList(any())).thenReturn(List.of(item));
        when(afterSaleConvert.toAfterSaleDTO(afterSale)).thenReturn(afterSaleDTO);

        final AfterSaleDTO result = afterSaleService.rejectAfterSale(767006L);

        assertEquals("AFS_TEST_REJECT", result.getAfterSaleNo());
        assertEquals(60L, afterSale.getStatus());
        assertEquals(0L, item.getApprovedQty());
        verify(afterSaleMapper).compareAndSetStatus(org.mockito.ArgumentMatchers.eq(767006L), org.mockito.ArgumentMatchers.eq(10L),
                org.mockito.ArgumentMatchers.eq(60L), org.mockito.ArgumentMatchers.any());
        verify(afterSaleMapper, never()).updateById(afterSale);
        verify(afterSaleItemMapper).updateById(item);
        final ArgumentCaptor<AfsAuditLog> logCaptor = ArgumentCaptor.forClass(AfsAuditLog.class);
        verify(auditLogMapper).insert(logCaptor.capture());
        assertEquals(2L, logCaptor.getValue().getAuditAction());
        assertEquals(10L, logCaptor.getValue().getBeforeStatus());
        assertEquals(60L, logCaptor.getValue().getAfterStatus());
        assertEquals(700005L, logCaptor.getValue().getAuditAccountId());
        final ArgumentCaptor<EventEnvelope> eventCaptor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(eventCaptor.capture());
        assertEquals("ORDER_ITEM_AFTERSALE_RESERVATION_RELEASE", eventCaptor.getValue().getEventType());
        final java.util.Map<?, ?> payload = (java.util.Map<?, ?>) eventCaptor.getValue().getPayload();
        assertEquals(767006L, payload.get("afterSaleId"));
        assertEquals(item.getOrderItemId(), payload.get("orderItemId"));
    }

    @Test
    void approveAfterSale_repeatSameResult_shouldReturnCurrentStateWithoutWriting() {
        final AfsAfterSale afterSale = new AfsAfterSale();
        afterSale.setId(767003L);
        afterSale.setAfterSaleNo("AFS_TEST_WAIT_REFUND");
        afterSale.setAfterSaleType(1L);
        afterSale.setStatus(30L);
        afterSale.setReservationConfirmStatus(20L);
        final AfterSaleDTO afterSaleDTO = new AfterSaleDTO();
        afterSaleDTO.setId(767003L);
        afterSaleDTO.setAfterSaleNo("AFS_TEST_WAIT_REFUND");
        when(afterSaleMapper.selectById(767003L)).thenReturn(afterSale);
        when(afterSaleConvert.toAfterSaleDTO(afterSale)).thenReturn(afterSaleDTO);

        final AfterSaleDTO result = afterSaleService.approveAfterSale(767003L);

        assertEquals("AFS_TEST_WAIT_REFUND", result.getAfterSaleNo());
        verify(afterSaleMapper, never()).updateById(afterSale);
        verify(afterSaleItemMapper, never()).updateById(org.mockito.ArgumentMatchers.any(AfsAfterSaleItem.class));
        verify(auditLogMapper, never()).insert(org.mockito.ArgumentMatchers.any(AfsAuditLog.class));
    }

    @Test
    void approveAfterSale_whenConcurrentApprovalWins_shouldReturnCurrentStateWithoutSideEffects() {
        final AfsAfterSale pending = new AfsAfterSale();
        pending.setId(767004L);
        pending.setAfterSaleType(1L);
        pending.setStatus(10L);
        pending.setReservationConfirmStatus(20L);
        final AfsAfterSale approved = new AfsAfterSale();
        approved.setId(767004L);
        approved.setAfterSaleType(1L);
        approved.setStatus(30L);
        final AfterSaleDTO expected = new AfterSaleDTO();
        when(afterSaleMapper.selectById(767004L)).thenReturn(pending);
        when(afterSaleMapper.selectByIdForUpdate(767004L)).thenReturn(approved);
        when(afterSaleMapper.compareAndSetStatus(org.mockito.ArgumentMatchers.eq(767004L), org.mockito.ArgumentMatchers.eq(10L),
                org.mockito.ArgumentMatchers.eq(30L), org.mockito.ArgumentMatchers.any()))
                .thenReturn(0);
        when(afterSaleConvert.toAfterSaleDTO(approved)).thenReturn(expected);

        assertEquals(expected, afterSaleService.approveAfterSale(767004L));

        verify(afterSaleItemMapper, never()).selectList(any());
        verify(afterSaleItemMapper, never()).updateById(any(AfsAfterSaleItem.class));
        verify(auditLogMapper, never()).insert(any(AfsAuditLog.class));
        verify(outboxPublisher, never()).enqueue(any(EventEnvelope.class));
    }

    @Test
    void approveAfterSale_whenConcurrentRejectWins_shouldThrowConflictWithoutSideEffects() {
        final AfsAfterSale pending = new AfsAfterSale();
        pending.setId(767005L);
        pending.setAfterSaleType(1L);
        pending.setStatus(10L);
        pending.setReservationConfirmStatus(20L);
        final AfsAfterSale rejected = new AfsAfterSale();
        rejected.setId(767005L);
        rejected.setAfterSaleType(1L);
        rejected.setStatus(60L);
        when(afterSaleMapper.selectById(767005L)).thenReturn(pending);
        when(afterSaleMapper.selectByIdForUpdate(767005L)).thenReturn(rejected);
        when(afterSaleMapper.compareAndSetStatus(org.mockito.ArgumentMatchers.eq(767005L), org.mockito.ArgumentMatchers.eq(10L),
                org.mockito.ArgumentMatchers.eq(30L), org.mockito.ArgumentMatchers.any()))
                .thenReturn(0);

        assertThrows(BusinessException.class, () -> afterSaleService.approveAfterSale(767005L));

        verify(afterSaleItemMapper, never()).selectList(any());
        verify(auditLogMapper, never()).insert(any(AfsAuditLog.class));
        verify(outboxPublisher, never()).enqueue(any(EventEnvelope.class));
    }

    @Test
    void requestRefund_callsPaymentDomainAndMovesToProcessing() {
        final AfsAfterSale afterSale = new AfsAfterSale();
        afterSale.setId(767010L);
        afterSale.setOrderId(900001L);
        afterSale.setStatus(30L);
        afterSale.setReservationConfirmStatus(20L);
        afterSale.setRefundAmount(new BigDecimal("10.00"));
        final AfterSaleDTO dto = new AfterSaleDTO();
        when(afterSaleMapper.selectById(767010L)).thenReturn(afterSale);
        when(afterSaleMapper.compareAndSetStatus(org.mockito.ArgumentMatchers.eq(767010L),
                org.mockito.ArgumentMatchers.eq(30L), org.mockito.ArgumentMatchers.eq(35L),
                org.mockito.ArgumentMatchers.any())).thenReturn(1);
        when(afterSaleMapper.bindRefundNoIfProcessing(org.mockito.ArgumentMatchers.eq(767010L),
                org.mockito.ArgumentMatchers.eq("RF_CREATED"), org.mockito.ArgumentMatchers.any())).thenReturn(1);
        when(paymentRefundGateway.createRefund(any(), any())).thenReturn("RF_CREATED");
        when(afterSaleConvert.toAfterSaleDTO(afterSale)).thenReturn(dto);
        final AfterSaleRefundVO request = new AfterSaleRefundVO();
        request.setIdempotentKey("AFS_REFUND_1");
        request.setOrderItemId(767101L);
        final AfsAfterSaleItem item = buildItem(767101L, 2L, 2L);
        item.setAfterSaleId(767010L);
        item.setOrderItemId(767101L);
        item.setRefundAmount(new BigDecimal("3.50"));
        when(afterSaleItemMapper.selectOne(any())).thenReturn(item);

        afterSaleService.requestRefund(767010L, request);

        verify(paymentRefundGateway).createRefund(afterSale, request);
        assertEquals(2L, request.getRefundQty());
        assertEquals(new BigDecimal("3.50"), request.getRefundAmount());
        assertEquals(35L, afterSale.getStatus());
        assertEquals("RF_CREATED", afterSale.getCurrentRefundNo());
        verify(afterSaleMapper, never()).updateById(afterSale);
    }

    @Test
    void retryRefund_callsPaymentRetryInsteadOfCreatingAnotherRefund() {
        final AfsAfterSale afterSale = new AfsAfterSale();
        afterSale.setId(767011L);
        afterSale.setOrderId(900002L);
        afterSale.setStatus(50L);
        afterSale.setReservationConfirmStatus(20L);
        final AfterSaleDTO dto = new AfterSaleDTO();
        when(afterSaleMapper.selectById(767011L)).thenReturn(afterSale);
        when(afterSaleMapper.compareAndSetStatus(org.mockito.ArgumentMatchers.eq(767011L),
                org.mockito.ArgumentMatchers.eq(50L), org.mockito.ArgumentMatchers.eq(35L),
                org.mockito.ArgumentMatchers.any())).thenReturn(1);
        when(afterSaleMapper.bindRefundNoIfProcessing(org.mockito.ArgumentMatchers.eq(767011L),
                org.mockito.ArgumentMatchers.eq("RF_RETRY"), org.mockito.ArgumentMatchers.any())).thenReturn(1);
        when(paymentRefundGateway.retryRefund(any(), any())).thenReturn("RF_RETRY");
        when(afterSaleConvert.toAfterSaleDTO(afterSale)).thenReturn(dto);
        final AfterSaleRefundVO request = new AfterSaleRefundVO();
        request.setIdempotentKey("AFS_REFUND_RETRY_1");

        afterSaleService.retryRefund(767011L, request);

        verify(paymentRefundGateway).retryRefund(afterSale, request);
        verify(paymentRefundGateway, never()).createRefund(afterSale, request);
        assertEquals(35L, afterSale.getStatus());
    }

    @Test
    void requestRefund_claimLoserMustNotCallPaymentForAnotherIdempotencyKey() {
        final AfsAfterSale pending = new AfsAfterSale();
        pending.setId(767012L);
        pending.setOrderId(900003L);
        pending.setStatus(30L);
        pending.setReservationConfirmStatus(20L);
        final AfsAfterSale processing = new AfsAfterSale();
        processing.setId(767012L);
        processing.setStatus(35L);
        processing.setCurrentRefundNo("RF_CONCURRENT_WINNER");
        when(afterSaleMapper.selectById(767012L)).thenReturn(pending);
        when(afterSaleMapper.compareAndSetStatus(org.mockito.ArgumentMatchers.eq(767012L),
                org.mockito.ArgumentMatchers.eq(30L), org.mockito.ArgumentMatchers.eq(35L),
                org.mockito.ArgumentMatchers.any())).thenReturn(0);
        when(afterSaleMapper.selectByIdForUpdate(767012L)).thenReturn(processing);
        when(afterSaleConvert.toAfterSaleDTO(processing)).thenReturn(new AfterSaleDTO());
        final AfsAfterSaleItem item = buildItem(767101L, 1L, 1L);
        item.setAfterSaleId(767012L);
        item.setOrderItemId(767101L);
        item.setRefundAmount(new BigDecimal("3.50"));
        when(afterSaleItemMapper.selectOne(any())).thenReturn(item);
        final AfterSaleRefundVO request = new AfterSaleRefundVO();
        request.setIdempotentKey("AFS_REFUND_OTHER_KEY");
        request.setOrderItemId(767101L);

        afterSaleService.requestRefund(767012L, request);

        verify(paymentRefundGateway, never()).createRefund(any(), any());
    }

    @Test
    void markRefundResult_rejectsStaleRefundNumber() {
        final AfsAfterSale processing = new AfsAfterSale();
        processing.setId(767013L);
        processing.setStatus(35L);
        processing.setCurrentRefundNo("RF_CURRENT");
        when(afterSaleMapper.selectById(767013L)).thenReturn(processing);

        assertThrows(BusinessException.class,
                () -> afterSaleService.markRefundResult(767013L, "RF_STALE", true, null));

        verify(afterSaleMapper, never()).updateById(any(AfsAfterSale.class));
        verify(auditLogMapper, never()).insert(any(AfsAuditLog.class));
    }

    @Test
    void markRefundFailureAfterSuccessReturnsSuccessWithoutWritingAnotherAuditLog() {
        final AfsAfterSale succeeded = new AfsAfterSale();
        succeeded.setId(767014L);
        succeeded.setStatus(40L);
        succeeded.setCurrentRefundNo("RF_FINAL");
        final AfterSaleDTO dto = new AfterSaleDTO();
        when(afterSaleMapper.selectById(767014L)).thenReturn(succeeded);
        when(afterSaleConvert.toAfterSaleDTO(succeeded)).thenReturn(dto);

        assertEquals(dto, afterSaleService.markRefundResult(767014L, "RF_FINAL", false, "渠道延迟失败"));

        verify(afterSaleMapper, never()).updateById(any(AfsAfterSale.class));
        verify(auditLogMapper, never()).insert(any(AfsAuditLog.class));
    }

    @Test
    void markRefundSuccess_updatesOnlyMatchingCurrentRefundWithCompareAndSet() {
        final AfsAfterSale processing = new AfsAfterSale();
        processing.setId(767015L);
        processing.setStatus(35L);
        processing.setCurrentRefundNo("RF_MATCHED");
        final AfterSaleDTO dto = new AfterSaleDTO();
        when(afterSaleMapper.selectById(767015L)).thenReturn(processing);
        when(afterSaleMapper.compareAndSetRefundStatus(org.mockito.ArgumentMatchers.eq(767015L),
                org.mockito.ArgumentMatchers.eq(35L), org.mockito.ArgumentMatchers.eq(40L),
                org.mockito.ArgumentMatchers.eq("RF_MATCHED"), org.mockito.ArgumentMatchers.any())).thenReturn(1);
        when(afterSaleConvert.toAfterSaleDTO(processing)).thenReturn(dto);

        assertEquals(dto, afterSaleService.markRefundResult(767015L, "RF_MATCHED", true, null));

        verify(afterSaleMapper, never()).updateById(any(AfsAfterSale.class));
        verify(auditLogMapper).insert(any(AfsAuditLog.class));
    }

    @Test
    void markRefundSuccess_whenFailureWinsFirstCas_promotesFailureWithSecondCasAndAuditsOnce() {
        final AfsAfterSale initiallyProcessing = new AfsAfterSale();
        initiallyProcessing.setId(767016L);
        initiallyProcessing.setStatus(35L);
        initiallyProcessing.setCurrentRefundNo("RF_SUCCESS_WINS");
        final AfsAfterSale concurrentlyFailed = new AfsAfterSale();
        concurrentlyFailed.setId(767016L);
        concurrentlyFailed.setStatus(50L);
        concurrentlyFailed.setCurrentRefundNo("RF_SUCCESS_WINS");
        final AfterSaleDTO dto = new AfterSaleDTO();
        dto.setStatus(40L);
        when(afterSaleMapper.selectById(767016L)).thenReturn(initiallyProcessing);
        when(afterSaleMapper.compareAndSetRefundStatus(org.mockito.ArgumentMatchers.eq(767016L),
                org.mockito.ArgumentMatchers.eq(35L), org.mockito.ArgumentMatchers.eq(40L),
                org.mockito.ArgumentMatchers.eq("RF_SUCCESS_WINS"), org.mockito.ArgumentMatchers.any()))
                .thenReturn(0);
        when(afterSaleMapper.selectByIdForUpdate(767016L)).thenReturn(concurrentlyFailed);
        when(afterSaleMapper.compareAndSetRefundStatus(org.mockito.ArgumentMatchers.eq(767016L),
                org.mockito.ArgumentMatchers.eq(50L), org.mockito.ArgumentMatchers.eq(40L),
                org.mockito.ArgumentMatchers.eq("RF_SUCCESS_WINS"), org.mockito.ArgumentMatchers.any()))
                .thenReturn(1);
        when(afterSaleConvert.toAfterSaleDTO(concurrentlyFailed)).thenReturn(dto);

        assertEquals(dto, afterSaleService.markRefundResult(767016L, "RF_SUCCESS_WINS", true, null));

        assertEquals(40L, concurrentlyFailed.getStatus());
        verify(afterSaleMapper).compareAndSetRefundStatus(org.mockito.ArgumentMatchers.eq(767016L),
                org.mockito.ArgumentMatchers.eq(50L), org.mockito.ArgumentMatchers.eq(40L),
                org.mockito.ArgumentMatchers.eq("RF_SUCCESS_WINS"), org.mockito.ArgumentMatchers.any());
        verify(auditLogMapper, times(1)).insert(any(AfsAuditLog.class));
    }

    private AfsAfterSaleItem buildItem(final Long id, final Long applyQty, final Long approvedQty) {
        final AfsAfterSaleItem item = new AfsAfterSaleItem();
        item.setId(id);
        item.setOrderItemId(id);
        item.setApplyQty(applyQty);
        item.setApprovedQty(approvedQty);
        item.setRefundAmount(BigDecimal.ONE);
        return item;
    }
    @Test
    void approveAfterSale_reservationPending_blocksAuditAndSideEffects() {
        final AfsAfterSale pending = new AfsAfterSale();
        pending.setId(767090L);
        pending.setStatus(10L);
        pending.setAfterSaleType(1L);
        pending.setReservationConfirmStatus(10L);
        when(afterSaleMapper.selectById(767090L)).thenReturn(pending);

        assertThrows(BusinessException.class, () -> afterSaleService.approveAfterSale(767090L));

        verify(afterSaleMapper, never()).compareAndSetStatus(any(), any(), any(), any());
        verify(afterSaleItemMapper, never()).selectList(any());
        verify(paymentRefundGateway, never()).createRefund(any(), any());
    }

    @Test
    void requestRefund_reservationFailed_blocksPaymentCall() {
        final AfsAfterSale afterSale = new AfsAfterSale();
        afterSale.setId(767091L);
        afterSale.setStatus(30L);
        afterSale.setReservationConfirmStatus(30L);
        when(afterSaleMapper.selectById(767091L)).thenReturn(afterSale);
        final AfterSaleRefundVO request = new AfterSaleRefundVO();
        request.setIdempotentKey("AFS_BLOCKED_REFUND");
        request.setOrderItemId(767101L);

        assertThrows(BusinessException.class, () -> afterSaleService.requestRefund(767091L, request));

        verify(paymentRefundGateway, never()).createRefund(any(), any());
        verify(afterSaleMapper, never()).compareAndSetStatus(any(), any(), any(), any());
    }

    @Test
    void recordReservationReceipt_successMovesPendingToConfirmedAndAudits() {
        final AfsAfterSale pending = new AfsAfterSale();
        pending.setId(767092L);
        pending.setStatus(10L);
        pending.setReservationConfirmStatus(10L);
        when(afterSaleMapper.selectById(767092L)).thenReturn(pending);
        when(afterSaleItemMapper.selectOne(any())).thenReturn(buildItem(767101L, 1L, 0L));
        when(afterSaleMapper.compareAndSetReservationConfirmStatus(
                org.mockito.ArgumentMatchers.eq(767092L), org.mockito.ArgumentMatchers.eq(10L),
                org.mockito.ArgumentMatchers.eq(20L), org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.any())).thenReturn(1);
        when(afterSaleConvert.toAfterSaleDTO(pending)).thenReturn(new AfterSaleDTO());
        final AfterSaleReservationReceiptVO receipt = new AfterSaleReservationReceiptVO();
        receipt.setConfirmed(true);
        receipt.setIdempotentKey("confirm:767092");
        receipt.setOrderItemId(767101L);

        afterSaleService.recordReservationReceipt(767092L, receipt);

        assertEquals(20L, pending.getReservationConfirmStatus());
        verify(auditLogMapper).insert(any(AfsAuditLog.class));
    }
}
