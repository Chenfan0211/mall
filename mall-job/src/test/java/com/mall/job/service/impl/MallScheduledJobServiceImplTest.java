package com.mall.job.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;

import com.mall.job.mapper.MallJobBizMapper;
import com.mall.job.dto.JobEventSource;
import com.mall.job.service.SystemTaskExecutionService;
import com.mall.job.service.PaymentQueryGateway;
import com.mall.job.service.PaymentRefundRetryGateway;
import com.mall.job.service.SplitRetryGateway;
import com.mall.job.service.DomainJobCommandGateway;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import java.util.List;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MallScheduledJobServiceImplTest {

    @Mock
    private MallJobBizMapper jobBizMapper;

    @Mock
    private SystemTaskExecutionService systemTaskExecutionService;

    @Mock
    private PaymentQueryGateway paymentQueryGateway;

    @Mock
    private PaymentRefundRetryGateway paymentRefundRetryGateway;

    @Mock
    private SplitRetryGateway splitRetryGateway;

    @Mock
    private DomainJobCommandGateway domainJobCommandGateway;

    private Clock clock;

    private MallScheduledJobServiceImpl mallScheduledJobService;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(Instant.parse("2026-06-26T02:00:00Z"), ZoneId.of("Asia/Shanghai"));
        mallScheduledJobService = new MallScheduledJobServiceImpl(
                jobBizMapper, systemTaskExecutionService, clock,
                paymentQueryGateway, paymentRefundRetryGateway, splitRetryGateway,
                domainJobCommandGateway);
    }

    @Test
    void closeTimeoutOrders_success() {
        when(systemTaskExecutionService.execute(eq("ORDER_CLOSE_TIMEOUT"), eq("未支付订单超时关闭"),
                eq("order"), eq("ALL"), anyString(), org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> {
                    final SystemTaskExecutionService.TaskAction action = invocation.getArgument(5);
                    return (long) action.execute();
                });
        when(domainJobCommandGateway.closeTimeoutOrder(anyString(), anyString())).thenReturn(1);
        when(jobBizMapper.selectTimeoutOrderEventSources()).thenReturn(List.of(
                new JobEventSource(1L, "ORD-1", "PAY-1"), new JobEventSource(2L, "ORD-2", "PAY-2")));

        final long affected = mallScheduledJobService.closeTimeoutOrders();

        assertEquals(2L, affected);
        verify(domainJobCommandGateway, times(2)).closeTimeoutOrder(anyString(), anyString());
    }

    @Test
    void closeDuePublishedPeriods_success() {
        mallScheduledJobService = new MallScheduledJobServiceImpl(
                jobBizMapper, systemTaskExecutionService, clock,
                paymentQueryGateway, paymentRefundRetryGateway, splitRetryGateway,
                domainJobCommandGateway);
        when(systemTaskExecutionService.execute(eq("SALE_PERIOD_CUTOFF"), eq("团期截团处理"),
                eq("sale_period"), eq("ALL"), anyString(), org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> {
                    final SystemTaskExecutionService.TaskAction action = invocation.getArgument(5);
                    return (long) action.execute();
                });
        when(domainJobCommandGateway.closePeriod(anyString(), anyString())).thenReturn(3);
        when(jobBizMapper.selectDuePeriodEventSources()).thenReturn(List.of(
                new JobEventSource(10L, "PERIOD-10"), new JobEventSource(11L, "PERIOD-11"),
                new JobEventSource(12L, "PERIOD-12")));

        final long affected = mallScheduledJobService.closeDuePublishedPeriods();

        assertEquals(9L, affected);
        verify(domainJobCommandGateway).closePeriod("PERIOD-10", "JOB-SALE_PERIOD_CUTOFF-PERIOD-10");
        verify(domainJobCommandGateway, times(3)).closePeriod(anyString(), anyString());
    }

    @Test
    void closeTimeoutOrders_tradeFailureDoesNotPublishDetachedTimeoutEvent() {
        when(systemTaskExecutionService.execute(eq("ORDER_CLOSE_TIMEOUT"), eq("未支付订单超时关闭"),
                eq("order"), eq("ALL"), anyString(), org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> {
                    final SystemTaskExecutionService.TaskAction action = invocation.getArgument(5);
                    return (long) action.execute();
                });
        when(jobBizMapper.selectTimeoutOrderEventSources()).thenReturn(
                List.of(new JobEventSource(1L, "ORD-1", "PAY-1")));
        doThrow(new RuntimeException("trade unavailable")).when(domainJobCommandGateway)
                .closeTimeoutOrder("ORD-1", "JOB-ORDER_PAY_TIMEOUT-ORD-1");

        assertThrows(RuntimeException.class, () -> mallScheduledJobService.closeTimeoutOrders());

    }

    @Test
    void closeTimeoutOrders_withoutPaymentTrade_delegatesWholeTransitionToTrade() {
        when(systemTaskExecutionService.execute(eq("ORDER_CLOSE_TIMEOUT"), eq("未支付订单超时关闭"),
                eq("order"), eq("ALL"), anyString(), org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> {
            final SystemTaskExecutionService.TaskAction action = invocation.getArgument(5);
            return (long) action.execute();
        });
        when(jobBizMapper.selectTimeoutOrderEventSources())
                .thenReturn(List.of(new JobEventSource(3L, "ORD-3", null)));
        when(domainJobCommandGateway.closeTimeoutOrder(anyString(), anyString())).thenReturn(1);

        mallScheduledJobService.closeTimeoutOrders();

        verify(domainJobCommandGateway).closeTimeoutOrder("ORD-3", "JOB-ORDER_PAY_TIMEOUT-ORD-3");
    }

    @Test
    void reconcilePendingPayments_queriesChannelThroughPaymentDomain() {
        when(systemTaskExecutionService.execute(eq("PAYMENT_QUERY_RECONCILE"), eq("支付查单补偿"),
                eq("payment"), eq("ALL"), anyString(), org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> {
            final SystemTaskExecutionService.TaskAction action = invocation.getArgument(5);
            return (long) action.execute();
        });
        when(jobBizMapper.selectPendingPaymentEventSources())
                .thenReturn(List.of(new JobEventSource(10L, "PAY-10", "PAY-10")));

        assertEquals(1L, mallScheduledJobService.reconcilePendingPayments());
        verify(paymentQueryGateway).reconcile("PAY-10", "JOB-PAYMENT-QUERY-PAY-10");
    }

    @Test
    void reconcileInventoryLockCompensations_callsWmsDomainForAbnormalLocks() {
        when(systemTaskExecutionService.execute(eq("INVENTORY_LOCK_COMPENSATION"), eq("库存锁释放异常补偿"),
                eq("inventory"), eq("ALL"), anyString(), org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> {
            final SystemTaskExecutionService.TaskAction action = invocation.getArgument(5);
            return (long) action.execute();
        });
        final JobEventSource failedRelease = new JobEventSource(99L, "ORD-99");
        failedRelease.setInventoryLockStatus(50L);
        failedRelease.setInventoryLockRetryCount(0L);
        when(jobBizMapper.selectInventoryLockCompensationSources()).thenReturn(List.of(failedRelease));

        assertEquals(1L, mallScheduledJobService.reconcileInventoryLockCompensations());
        verify(domainJobCommandGateway).retryInventoryRelease("ORD-99", "JOB-INVENTORY-RELEASE-ORD-99-R1");
    }

    @Test
    void reconcileInventoryLockCompensations_recoversStuckSaleAndReleaseRequests() {
        when(systemTaskExecutionService.execute(eq("INVENTORY_LOCK_COMPENSATION"), eq("库存锁释放异常补偿"),
                eq("inventory"), eq("ALL"), anyString(), org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> {
                    final SystemTaskExecutionService.TaskAction action = invocation.getArgument(5);
                    return (long) action.execute();
                });
        final JobEventSource saleRequested = new JobEventSource(60L, "ORD-60");
        saleRequested.setInventoryLockStatus(60L);
        saleRequested.setInventoryLockRetryCount(1L);
        final JobEventSource releaseRequested = new JobEventSource(70L, "ORD-70");
        releaseRequested.setInventoryLockStatus(70L);
        releaseRequested.setInventoryLockRetryCount(2L);
        when(jobBizMapper.selectInventoryLockCompensationSources())
                .thenReturn(List.of(saleRequested, releaseRequested));

        assertEquals(2L, mallScheduledJobService.reconcileInventoryLockCompensations());

        verify(domainJobCommandGateway).retryInventorySaleConfirmation(
                "ORD-60", "JOB-INVENTORY-SALE-ORD-60-R2");
        verify(domainJobCommandGateway).retryInventoryRelease(
                "ORD-70", "JOB-INVENTORY-RELEASE-ORD-70-R3");
    }

    @Test
    void retryFailedRefunds_success() {
        when(systemTaskExecutionService.execute(eq("REFUND_RETRY"), eq("退款失败重试"),
                eq("refund"), eq("ALL"), anyString(), org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> {
                    final SystemTaskExecutionService.TaskAction action = invocation.getArgument(5);
                    return (long) action.execute();
                });
        when(paymentRefundRetryGateway.retryFailedRefunds(anyString())).thenReturn(5);

        final long affected = mallScheduledJobService.retryFailedRefunds();

        assertEquals(5L, affected);
        verify(paymentRefundRetryGateway).retryFailedRefunds(anyString());
    }

    @Test
    void retryFailedSplits_usesFinanceDomainCommand() {
        when(systemTaskExecutionService.execute(eq("SPLIT_RETRY"), eq("分账失败重试"), eq("split"), eq("ALL"),
                anyString(), org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> {
            final SystemTaskExecutionService.TaskAction action = invocation.getArgument(5);
            return (long) action.execute();
        });
        when(splitRetryGateway.retryFailedSplits(anyString())).thenReturn(2);

        assertEquals(2L, mallScheduledJobService.retryFailedSplits());
        verify(splitRetryGateway).retryFailedSplits(anyString());
    }

    @Test
    void detectLowInventory_success() {
        when(systemTaskExecutionService.execute(eq("LOW_INVENTORY_CHECK"), eq("低库存补货检测"),
                eq("inventory"), eq("ALL"), anyString(), org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> {
                    final SystemTaskExecutionService.TaskAction action = invocation.getArgument(5);
                    return (long) action.execute();
                });
        when(jobBizMapper.detectLowInventory()).thenReturn(2);

        final long affected = mallScheduledJobService.detectLowInventory();

        assertEquals(2L, affected);
        verify(jobBizMapper).detectLowInventory();
    }
}
