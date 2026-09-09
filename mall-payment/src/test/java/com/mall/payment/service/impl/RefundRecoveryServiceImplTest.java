package com.mall.payment.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.payment.entity.PayRefundTrade;
import com.mall.payment.mapper.PayRefundTradeMapper;
import com.mall.payment.service.PaymentCommandService;
import com.mall.payment.service.RefundQueryOrchestrator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RefundRecoveryServiceImplTest {

    @Mock
    private PayRefundTradeMapper refundTradeMapper;

    @Mock
    private PaymentCommandService paymentCommandService;

    @Mock
    private RefundQueryOrchestrator refundQueryOrchestrator;

    @Test
    void recoverQueriesProcessingRefundAndReopensFailedOriginalRefund() {
        final PayRefundTrade processing = refund(1L, "RF_PROCESSING", 101L, 20L);
        final PayRefundTrade failed = refund(2L, "RF_FAILED", 102L, 40L);
        when(refundTradeMapper.selectRecoverableRefunds(200)).thenReturn(List.of(processing, failed));

        final RefundRecoveryServiceImpl service =
                new RefundRecoveryServiceImpl(refundTradeMapper, paymentCommandService, refundQueryOrchestrator);

        assertEquals(2, service.recover("JOB-REFUND-RECOVERY-1"));
        verify(refundQueryOrchestrator).queryRefund("RF_PROCESSING");
        verify(paymentCommandService).retryRefund(102L, "JOB-REFUND-RECOVERY-1:RF_FAILED");
    }

    private PayRefundTrade refund(final Long id, final String refundNo, final Long afterSaleId, final Long status) {
        final PayRefundTrade refund = new PayRefundTrade();
        refund.setId(id);
        refund.setRefundNo(refundNo);
        refund.setAfterSaleId(afterSaleId);
        refund.setRefundStatus(status);
        return refund;
    }
}
