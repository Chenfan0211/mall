package com.mall.payment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.api.payment.dto.RefundTradeDTO;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.test.util.AopTestUtils;

class RefundSubmissionOrchestratorTest {

    private AnnotationConfigApplicationContext context;
    private FakeRefundSubmissionStateService stateService;
    private WechatPaymentGateway gateway;
    private RefundSubmissionOrchestrator orchestrator;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext(TestConfiguration.class);
        stateService = AopTestUtils.getUltimateTargetObject(
                context.getBean(FakeRefundSubmissionStateService.class));
        gateway = context.getBean(WechatPaymentGateway.class);
        orchestrator = context.getBean(RefundSubmissionOrchestrator.class);
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void submitRefundCallsChannelOnlyAfterClaimTransactionCommits() {
        when(gateway.submitRefund(any())).thenAnswer(invocation -> {
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
            return WechatPaymentGateway.RefundSubmission.success("WX_RF_1");
        });

        when(gateway.channelType()).thenReturn(WechatPaymentGateway.SANDBOX_WECHAT_CHANNEL_TYPE);

        final RefundTradeDTO result = orchestrator.submitRefund(766001L);

        assertTrue(stateService.claimSawTransaction);
        assertTrue(stateService.applySawTransaction);
        assertEquals(State.SUCCESS, stateService.state);
        assertEquals("SANDBOX", result.getEnvironmentMode());
    }

    @Test
    void repeatedRefundRequestedSubmissionDoesNotCallChannelAgain() {
        when(gateway.submitRefund(any()))
                .thenReturn(WechatPaymentGateway.RefundSubmission.success("WX_RF_1"));

        orchestrator.submitRefund(766001L);
        orchestrator.submitRefund(766001L);

        verify(gateway, times(1)).submitRefund(any());
        assertEquals(1, stateService.applyCount);
    }

    @Test
    void channelExceptionLeavesClaimedRefundProcessingForQueryRecovery() {
        when(gateway.submitRefund(any())).thenThrow(new IllegalStateException("channel timeout"));

        assertThrows(IllegalStateException.class, () -> orchestrator.submitRefund(766001L));

        assertEquals(State.PROCESSING, stateService.state);
        assertEquals(0, stateService.applyCount);
    }

    @Configuration
    @EnableTransactionManagement(proxyTargetClass = true)
    static class TestConfiguration {

        @Bean
        PlatformTransactionManager transactionManager() {
            return new TestTransactionManager();
        }

        @Bean
        FakeRefundSubmissionStateService stateService() {
            return new FakeRefundSubmissionStateService();
        }

        @Bean
        WechatPaymentGateway gateway() {
            return mock(WechatPaymentGateway.class);
        }

        @Bean
        RefundSubmissionOrchestrator orchestrator(final RefundSubmissionStateService stateService,
                final WechatPaymentGateway gateway) {
            return new RefundSubmissionOrchestrator(stateService, gateway);
        }
    }

    enum State { WAIT, PROCESSING, SUCCESS }

    static class FakeRefundSubmissionStateService implements RefundSubmissionStateService {
        private State state = State.WAIT;
        private boolean claimSawTransaction;
        private boolean applySawTransaction;
        private int applyCount;

        @Override
        @Transactional
        public SubmissionClaim claim(final Long refundId) {
            claimSawTransaction = TransactionSynchronizationManager.isActualTransactionActive();
            final RefundTradeDTO current = new RefundTradeDTO();
            current.setRefundNo("RF_1");
            if (state != State.WAIT) {
                return SubmissionClaim.alreadyClaimed(current);
            }
            state = State.PROCESSING;
            return SubmissionClaim.claimed(current, new WechatPaymentGateway.RefundRequest(
                    "RF_1", "PAY_1", new BigDecimal("10.00"), new BigDecimal("10.00"),
                    "售后退款", null));
        }

        @Override
        public RefundQueryClaim prepareQuery(final String refundNo) {
            throw new UnsupportedOperationException();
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
            final RefundTradeDTO result = new RefundTradeDTO();
            result.setRefundNo("RF_1");
            return result;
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
