package com.mall.finance.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.finance.dto.CommissionDetailDTO;
import com.mall.api.finance.dto.SplitFlowDTO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.finance.convert.FinanceConvert;
import com.mall.finance.entity.FinCommissionDetail;
import com.mall.finance.entity.FinSplitFlow;
import com.mall.finance.mapper.FinCommissionDetailMapper;
import com.mall.finance.mapper.FinSplitFlowMapper;
import com.mall.finance.mapper.FinAccountMapper;
import com.mall.finance.mapper.FinAccountFlowMapper;
import com.mall.finance.entity.FinAccount;
import com.mall.finance.entity.FinAccountFlow;
import com.mall.finance.service.OrderItemSnapshotGateway;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CommissionServiceImplTest {

    @Mock
    private FinCommissionDetailMapper commissionDetailMapper;

    @Mock
    private FinSplitFlowMapper splitFlowMapper;

    @Mock
    private FinanceConvert financeConvert;

    @Mock
    private FinAccountMapper accountMapper;

    @Mock
    private FinAccountFlowMapper accountFlowMapper;

    @Mock
    private OrderItemSnapshotGateway orderItemSnapshotGateway;

    @InjectMocks
    private CommissionServiceImpl commissionService;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient().when(accountMapper.decreaseAvailableAmount(any(), any(), any())).thenReturn(1);
    }

    @Test
    void pageCommissionDetails_success() {
        final FinCommissionDetail detail = new FinCommissionDetail();
        detail.setId(790201L);
        detail.setCommissionNo("COM_TEST_WAIT_CALC");
        final CommissionDetailDTO detailDTO = new CommissionDetailDTO();
        detailDTO.setId(790201L);
        detailDTO.setCommissionNo("COM_TEST_WAIT_CALC");
        final Page<FinCommissionDetail> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(detail));
        when(commissionDetailMapper.selectPage(any(), any())).thenReturn(page);
        when(financeConvert.toCommissionDetailDTO(detail)).thenReturn(detailDTO);

        final PageResult<CommissionDetailDTO> result = commissionService.pageCommissionDetails(null);

        assertEquals(1L, result.getTotal());
        assertEquals("COM_TEST_WAIT_CALC", result.getList().get(0).getCommissionNo());
    }

    @Test
    void getCommissionDetail_notFound_throwNotFound() {
        when(commissionDetailMapper.selectById(790999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> commissionService.getCommissionDetail(790999L));
    }

    @Test
    void pageSplitFlows_success() {
        final FinSplitFlow splitFlow = new FinSplitFlow();
        splitFlow.setId(790301L);
        splitFlow.setSplitNo("SPLIT_TEST_WAIT");
        final SplitFlowDTO splitDTO = new SplitFlowDTO();
        splitDTO.setId(790301L);
        splitDTO.setSplitNo("SPLIT_TEST_WAIT");
        final Page<FinSplitFlow> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(splitFlow));
        when(splitFlowMapper.selectPage(any(), any())).thenReturn(page);
        when(financeConvert.toSplitFlowDTO(splitFlow)).thenReturn(splitDTO);

        final PageResult<SplitFlowDTO> result = commissionService.pageSplitFlows(null);

        assertEquals(1L, result.getTotal());
        assertEquals("SPLIT_TEST_WAIT", result.getList().get(0).getSplitNo());
    }

    @Test
    void getSplitFlow_notFound_throwNotFound() {
        when(splitFlowMapper.selectById(790999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> commissionService.getSplitFlow(790999L));
    }

    @Test
    void clawbackByOrderItem_fullRefundDeductsWholeCommission() {
        final FinCommissionDetail detail = commissionDetail(new BigDecimal("10.0000"), 0L,
                new BigDecimal("0.0000"));
        final FinAccount account = account(new BigDecimal("10.0000"));
        when(commissionDetailMapper.selectForClawback(900401L, 900402L)).thenReturn(List.of(detail));
        when(accountFlowMapper.selectOne(any())).thenReturn(null);
        when(accountMapper.selectOne(any())).thenReturn(account);
        when(orderItemSnapshotGateway.getOrderItem(900402L))
                .thenReturn(new OrderItemSnapshotGateway.Snapshot(900401L, 5L));

        final int changed = commissionService.clawbackByOrderItem(900401L, 900402L, 5L,
                new BigDecimal("50.0000"), "RF_CLAWBACK_1", "RF_CLAWBACK_1:900402");

        assertEquals(1, changed);
        assertEquals(40L, detail.getStatus());
        assertEquals(5L, detail.getClawedBackQty());
        assertEquals(new BigDecimal("10.0000"), detail.getClawedBackAmount());
        assertEquals(new BigDecimal("0.0000"), account.getAvailableAmount());
        org.mockito.Mockito.verify(accountFlowMapper).insert(any(FinAccountFlow.class));
        org.mockito.Mockito.verify(commissionDetailMapper).updateById(detail);
    }

    @Test
    void clawbackByOrderItem_partialRefundDeductsCommissionByQuantity() {
        final FinCommissionDetail detail = commissionDetail(new BigDecimal("10.0000"), 0L,
                new BigDecimal("0.0000"));
        final FinAccount account = account(new BigDecimal("10.0000"));
        when(commissionDetailMapper.selectForClawback(900401L, 900402L)).thenReturn(List.of(detail));
        when(accountFlowMapper.selectOne(any())).thenReturn(null);
        when(accountMapper.selectOne(any())).thenReturn(account);
        when(orderItemSnapshotGateway.getOrderItem(900402L))
                .thenReturn(new OrderItemSnapshotGateway.Snapshot(900401L, 5L));

        final int changed = commissionService.clawbackByOrderItem(900401L, 900402L, 2L,
                new BigDecimal("20.0000"), "RF_PARTIAL_1", "RF_PARTIAL_1:900402");

        assertEquals(1, changed);
        assertEquals(30L, detail.getStatus());
        assertEquals(2L, detail.getClawedBackQty());
        assertEquals(new BigDecimal("4.0000"), detail.getClawedBackAmount());
        assertEquals(new BigDecimal("6.0000"), account.getAvailableAmount());
    }

    @Test
    void clawbackByOrderItem_rejectsCumulativeRefundOverOrderItemQuantity() {
        final FinCommissionDetail detail = commissionDetail(new BigDecimal("10.0000"), 4L,
                new BigDecimal("8.0000"));
        when(commissionDetailMapper.selectForClawback(900401L, 900402L)).thenReturn(List.of(detail));
        when(orderItemSnapshotGateway.getOrderItem(900402L))
                .thenReturn(new OrderItemSnapshotGateway.Snapshot(900401L, 5L));

        assertThrows(BusinessException.class, () -> commissionService.clawbackByOrderItem(900401L, 900402L, 2L,
                new BigDecimal("20.0000"), "RF_OVER_LIMIT", "RF_OVER_LIMIT:900402"));

        org.mockito.Mockito.verifyNoInteractions(accountMapper, accountFlowMapper);
    }

    @Test
    void clawbackByOrderItem_rejectsInsufficientBalanceWithoutWritingPartialFlow() {
        final FinCommissionDetail detail = commissionDetail(new BigDecimal("10.0000"), 0L,
                new BigDecimal("0.0000"));
        final FinAccount account = account(new BigDecimal("3.0000"));
        when(commissionDetailMapper.selectForClawback(900401L, 900402L)).thenReturn(List.of(detail));
        when(accountFlowMapper.selectOne(any())).thenReturn(null);
        when(accountMapper.selectOne(any())).thenReturn(account);
        when(orderItemSnapshotGateway.getOrderItem(900402L))
                .thenReturn(new OrderItemSnapshotGateway.Snapshot(900401L, 5L));

        assertThrows(BusinessException.class, () -> commissionService.clawbackByOrderItem(900401L, 900402L, 2L,
                new BigDecimal("20.0000"), "RF_BALANCE_LOW", "RF_BALANCE_LOW:900402"));

        org.mockito.Mockito.verify(accountFlowMapper, org.mockito.Mockito.never()).insert(any(FinAccountFlow.class));
        org.mockito.Mockito.verify(commissionDetailMapper, org.mockito.Mockito.never()).updateById(detail);
    }

    @Test
    void clawbackByOrderItem_rejectsWhenConditionalBalanceDeductionLosesRace() {
        final FinCommissionDetail detail = commissionDetail(new BigDecimal("10.0000"), 0L,
                new BigDecimal("0.0000"));
        final FinAccount account = account(new BigDecimal("10.0000"));
        when(commissionDetailMapper.selectForClawback(900401L, 900402L)).thenReturn(List.of(detail));
        when(accountFlowMapper.selectOne(any())).thenReturn(null);
        when(accountMapper.selectOne(any())).thenReturn(account);
        when(accountMapper.decreaseAvailableAmount(any(), any(), any())).thenReturn(0);
        when(orderItemSnapshotGateway.getOrderItem(900402L))
                .thenReturn(new OrderItemSnapshotGateway.Snapshot(900401L, 5L));

        assertThrows(BusinessException.class, () -> commissionService.clawbackByOrderItem(900401L, 900402L, 2L,
                new BigDecimal("20.0000"), "RF_RACE", "RF_RACE:900402"));

        org.mockito.Mockito.verify(accountFlowMapper, org.mockito.Mockito.never()).insert(any(FinAccountFlow.class));
        org.mockito.Mockito.verify(commissionDetailMapper, org.mockito.Mockito.never()).updateById(detail);
    }

    @Test
    void clawbackByOrderItem_duplicateEventReturnsOriginalResultWithoutSecondDebit() {
        final FinCommissionDetail detail = commissionDetail(new BigDecimal("10.0000"), 0L,
                new BigDecimal("0.0000"));
        final FinAccount account = account(new BigDecimal("10.0000"));
        when(commissionDetailMapper.selectForClawback(900401L, 900402L)).thenReturn(List.of(detail));
        when(accountFlowMapper.selectOne(any())).thenReturn(null);
        when(accountMapper.selectOne(any())).thenReturn(account);
        when(orderItemSnapshotGateway.getOrderItem(900402L))
                .thenReturn(new OrderItemSnapshotGateway.Snapshot(900401L, 5L));

        final int first = commissionService.clawbackByOrderItem(900401L, 900402L, 2L,
                new BigDecimal("20.0000"), "RF_DUPLICATE", "RF_DUPLICATE:900402");
        final int duplicate = commissionService.clawbackByOrderItem(900401L, 900402L, 2L,
                new BigDecimal("20.0000"), "RF_DUPLICATE", "RF_DUPLICATE:900402");

        assertEquals(1, first);
        assertEquals(first, duplicate);
        assertEquals(new BigDecimal("6.0000"), account.getAvailableAmount());
        org.mockito.Mockito.verify(accountFlowMapper, org.mockito.Mockito.times(1)).insert(any(FinAccountFlow.class));
    }

    @Test
    void clawbackByOrderItem_readsOrderSnapshotBeforeLockingEligibleCommissionDetails() {
        final FinCommissionDetail detail = commissionDetail(new BigDecimal("10.0000"), 0L,
                new BigDecimal("0.0000"));
        final FinAccount account = account(new BigDecimal("10.0000"));
        when(orderItemSnapshotGateway.getOrderItem(900402L))
                .thenReturn(new OrderItemSnapshotGateway.Snapshot(900401L, 5L));
        when(commissionDetailMapper.selectForClawback(900401L, 900402L)).thenReturn(List.of(detail));
        when(accountFlowMapper.selectOne(any())).thenReturn(null);
        when(accountMapper.selectOne(any())).thenReturn(account);

        assertEquals(1, commissionService.clawbackByOrderItem(900401L, 900402L, 2L,
                new BigDecimal("20.0000"), "RF_LOCK_ORDER", "RF_LOCK_ORDER:900402"));

        final org.mockito.InOrder order = org.mockito.Mockito.inOrder(orderItemSnapshotGateway,
                commissionDetailMapper);
        order.verify(orderItemSnapshotGateway).getOrderItem(900402L);
        order.verify(commissionDetailMapper).selectForClawback(900401L, 900402L);
    }

    @Test
    void clawbackByOrderItem_serializesDifferentRefundNumbersOnLockedCommissionDetail() {
        final FinCommissionDetail detail = commissionDetail(new BigDecimal("10.0000"), 0L,
                new BigDecimal("0.0000"));
        final FinAccount account = account(new BigDecimal("10.0000"));
        when(orderItemSnapshotGateway.getOrderItem(900402L))
                .thenReturn(new OrderItemSnapshotGateway.Snapshot(900401L, 5L));
        when(commissionDetailMapper.selectForClawback(900401L, 900402L)).thenReturn(List.of(detail));
        when(accountFlowMapper.selectOne(any())).thenReturn(null);
        when(accountMapper.selectOne(any())).thenReturn(account);

        assertEquals(1, commissionService.clawbackByOrderItem(900401L, 900402L, 2L,
                new BigDecimal("20.0000"), "RF_LOCK_FIRST", "RF_LOCK_FIRST:900402"));
        assertThrows(BusinessException.class, () -> commissionService.clawbackByOrderItem(900401L, 900402L, 4L,
                new BigDecimal("40.0000"), "RF_LOCK_SECOND", "RF_LOCK_SECOND:900402"));

        assertEquals(2L, detail.getClawedBackQty());
        org.mockito.Mockito.verify(commissionDetailMapper, org.mockito.Mockito.times(2))
                .selectForClawback(900401L, 900402L);
        org.mockito.Mockito.verify(accountMapper, org.mockito.Mockito.times(1))
                .decreaseAvailableAmount(any(), any(), any());
    }

    @Test
    void clawbackByOrderItem_storesFixedLengthHashForMaximumLengthBusinessKey() {
        final FinCommissionDetail detail = commissionDetail(new BigDecimal("10.0000"), 0L,
                new BigDecimal("0.0000"));
        detail.setCommissionNo("C".repeat(64));
        final FinAccount account = account(new BigDecimal("10.0000"));
        final String refundNo = "R".repeat(64);
        when(orderItemSnapshotGateway.getOrderItem(900402L))
                .thenReturn(new OrderItemSnapshotGateway.Snapshot(900401L, 5L));
        when(commissionDetailMapper.selectForClawback(900401L, 900402L)).thenReturn(List.of(detail));
        when(accountFlowMapper.selectOne(any())).thenReturn(null);
        when(accountMapper.selectOne(any())).thenReturn(account);

        commissionService.clawbackByOrderItem(900401L, 900402L, 1L, new BigDecimal("10.0000"), refundNo,
                refundNo + ":900402");

        final org.mockito.ArgumentCaptor<FinAccountFlow> flow = org.mockito.ArgumentCaptor
                .forClass(FinAccountFlow.class);
        org.mockito.Mockito.verify(accountFlowMapper).insert(flow.capture());
        assertEquals(64, flow.getValue().getBizNo().length());
        org.junit.jupiter.api.Assertions.assertTrue(flow.getValue().getBizNo().matches("[0-9a-f]{64}"));
        org.junit.jupiter.api.Assertions.assertTrue(flow.getValue().getRemark().contains(refundNo));
    }

    @Test
    void settleCompletedOrder_creditsAccountAndCreatesIdempotentSplit() {
        final FinCommissionDetail detail = commissionDetail(new BigDecimal("10.0000"), 0L,
                new BigDecimal("0.0000"));
        detail.setStatus(20L);
        final FinAccount account = account(new BigDecimal("5.0000"));
        when(commissionDetailMapper.selectForSettlement(900401L)).thenReturn(List.of(detail));
        when(splitFlowMapper.selectOne(any())).thenReturn(null);
        when(accountMapper.selectOne(any())).thenReturn(account);
        when(accountMapper.increaseAvailableAmount(any(), any(), any())).thenReturn(1);

        final int changed = commissionService.settleCompletedOrder(900401L, "ORDER_COMPLETED-900401");

        assertEquals(1, changed);
        assertEquals(30L, detail.getStatus());
        org.mockito.Mockito.verify(accountMapper).increaseAvailableAmount(eq(account.getId()),
                eq(new BigDecimal("10.0000")), any());
        org.mockito.Mockito.verify(accountFlowMapper).insert(any(FinAccountFlow.class));
        org.mockito.Mockito.verify(splitFlowMapper).insert(any(FinSplitFlow.class));
        org.mockito.Mockito.verify(commissionDetailMapper).updateById(detail);
    }

    @Test
    void retryFailedSplitsClaimsFailureBeforeCreditingAndCompletesOriginalFlow() {
        final FinSplitFlow failed = new FinSplitFlow();
        failed.setId(790501L);
        failed.setSplitNo("SPLIT_FAILED_1");
        failed.setCommissionId(790401L);
        failed.setOrderId(900401L);
        failed.setSubjectType(2L);
        failed.setSubjectId(720001L);
        failed.setSplitAmount(new BigDecimal("10.0000"));
        failed.setSplitStatus(40L);
        failed.setIdempotentKey("ORDER_COMPLETED-900401:790401");
        final FinCommissionDetail detail = commissionDetail(new BigDecimal("10.0000"), 0L,
                new BigDecimal("0.0000"));
        detail.setStatus(20L);
        final FinAccount account = account(new BigDecimal("5.0000"));
        when(splitFlowMapper.selectFailedForRetry(200)).thenReturn(List.of(failed));
        when(splitFlowMapper.claimFailedForRetry(eq(790501L), eq("JOB-SPLIT-1"), any())).thenReturn(1);
        when(commissionDetailMapper.selectById(790401L)).thenReturn(detail);
        when(accountMapper.selectOne(any())).thenReturn(account);
        when(accountFlowMapper.selectOne(any())).thenReturn(null);
        when(accountMapper.increaseAvailableAmount(any(), any(), any())).thenReturn(1);
        when(splitFlowMapper.markRetrySuccess(eq(790501L), any())).thenReturn(1);

        assertEquals(1, commissionService.retryFailedSplits("JOB-SPLIT-1"));

        final org.mockito.InOrder order = org.mockito.Mockito.inOrder(splitFlowMapper, accountMapper);
        order.verify(splitFlowMapper).claimFailedForRetry(eq(790501L), eq("JOB-SPLIT-1"), any());
        order.verify(accountMapper).increaseAvailableAmount(eq(account.getId()), eq(new BigDecimal("10.0000")), any());
        order.verify(splitFlowMapper).markRetrySuccess(eq(790501L), any());
        assertEquals(30L, detail.getStatus());
    }

    private FinCommissionDetail commissionDetail(final BigDecimal amount, final Long clawedBackQty,
            final BigDecimal clawedBackAmount) {
        final FinCommissionDetail detail = new FinCommissionDetail();
        detail.setId(790401L);
        detail.setCommissionNo("COM_CLAWBACK_1");
        detail.setOrderId(900401L);
        detail.setOrderItemId(900402L);
        detail.setSubjectType(2L);
        detail.setSubjectId(720001L);
        detail.setCommissionAmount(amount);
        detail.setClawedBackQty(clawedBackQty);
        detail.setClawedBackAmount(clawedBackAmount);
        detail.setStatus(30L);
        return detail;
    }

    private FinAccount account(final BigDecimal availableAmount) {
        final FinAccount account = new FinAccount();
        account.setId(790403L);
        account.setSubjectType(2L);
        account.setSubjectId(720001L);
        account.setAvailableAmount(availableAmount);
        return account;
    }
}
