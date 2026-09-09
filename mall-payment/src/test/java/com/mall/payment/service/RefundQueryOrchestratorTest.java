package com.mall.payment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.api.payment.dto.RefundTradeDTO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class RefundQueryOrchestratorTest {

    private AnnotationConfigApplicationContext context;
    private FakeRefundStateService stateService;
    private WechatPaymentGateway gateway;
    private RefundQueryOrchestrator orchestrator;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext(TestConfiguration.class);
        stateService = AopTestUtils.getUltimateTargetObject(context.getBean(FakeRefundStateService.class));
        gateway = context.getBean(WechatPaymentGateway.class);
        orchestrator = context.getBean(RefundQueryOrchestrator.class);
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void queryRefundCallsChannelOnlyAfterReadTransactionCommits() {
        when(gateway.queryRefund("RF_1")).thenAnswer(invocation -> {
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
            return WechatPaymentGateway.RefundSubmission.success("WX_RF_1");
        });

        when(gateway.channelType()).thenReturn(WechatPaymentGateway.SANDBOX_WECHAT_CHANNEL_TYPE);

        final RefundTradeDTO result = orchestrator.queryRefund("RF_1");

        assertTrue(stateService.prepareQuerySawTransaction);
        assertTrue(stateService.applySawTransaction);
        assertEquals(State.SUCCESS, stateService.state);
        assertEquals("SANDBOX", result.getEnvironmentMode());
    }

    @Test
    void terminalRefundQueryReplayReturnsLocalStateWithoutChannelCall() {
        stateService.state = State.SUCCESS;

        final RefundTradeDTO result = orchestrator.queryRefund("RF_1");

        assertEquals("RF_1", result.getRefundNo());
        verify(gateway, never()).queryRefund("RF_1");
        verify(gateway, never()).submitRefund(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void processingRefundQueryNeverSubmitsAndChannelExceptionKeepsProcessing() {
        when(gateway.queryRefund("RF_1")).thenThrow(new IllegalStateException("query timeout"));

        assertThrows(IllegalStateException.class, () -> orchestrator.queryRefund("RF_1"));

        assertEquals(State.PROCESSING, stateService.state);
        assertEquals(0, stateService.applyCount);
        verify(gateway, never()).submitRefund(org.mockito.ArgumentMatchers.any());
    }

    @Configuration
    @EnableTransactionManagement(proxyTargetClass = true)
    static class TestConfiguration {

        @Bean
        PlatformTransactionManager transactionManager() {
            return new TestTransactionManager();
        }

        @Bean
        FakeRefundStateService stateService() {
            return new FakeRefundStateService();
        }

        @Bean
        WechatPaymentGateway gateway() {
            return mock(WechatPaymentGateway.class);
        }

        @Bean
        RefundQueryOrchestrator orchestrator(final RefundSubmissionStateService stateService,
                final WechatPaymentGateway gateway) {
            return new RefundQueryOrchestrator(stateService, gateway);
        }
    }

    enum State { PROCESSING, SUCCESS }

    static class FakeRefundStateService implements RefundSubmissionStateService {
        private State state = State.PROCESSING;
        private boolean prepareQuerySawTransaction;
        private boolean applySawTransaction;
        private int applyCount;

        @Override
        public SubmissionClaim claim(final Long refundId) {
            return SubmissionClaim.alreadyClaimed(current());
        }

        @Override
        @Transactional
        public RefundQueryClaim prepareQuery(final String refundNo) {
            prepareQuerySawTransaction = TransactionSynchronizationManager.isActualTransactionActive();
            if (state != State.PROCESSING) {
                return RefundQueryClaim.alreadyResolved(current());
            }
            return RefundQueryClaim.queryable(766001L, current());
        }

        @Override
        @Transactional
        public RefundTradeDTO applyResult(final Long refundId,
                final WechatPaymentGateway.RefundSubmission submission) {
            applySawTransaction = TransactionSynchronizationManager.isActualTransactionActive();
            applyCount++;
            if (submission.status() == WechatPaymentGateway.RefundSubmission.Status.SUCCESS) {
                state = State.SUCCESS;
            }
            return current();
        }

        private RefundTradeDTO current() {
            final RefundTradeDTO current = new RefundTradeDTO();
            current.setRefundNo("RF_1");
            return current;
        }
    }

    static class TestTransactionManager extends AbstractPlatformTransactionManager {
        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(final Object transaction, final TransactionDefinition definition) {
        }

        @Override
        protected void doCommit(final DefaultTransactionStatus status) {
        }

        @Override
        protected void doRollback(final DefaultTransactionStatus status) {
        }
    }
}
