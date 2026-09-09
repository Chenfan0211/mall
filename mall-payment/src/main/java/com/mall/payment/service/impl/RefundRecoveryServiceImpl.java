package com.mall.payment.service.impl;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.payment.entity.PayRefundTrade;
import com.mall.payment.mapper.PayRefundTradeMapper;
import com.mall.payment.service.PaymentCommandService;
import com.mall.payment.service.RefundQueryOrchestrator;
import com.mall.payment.service.RefundRecoveryService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Scans only payment-owned records. Each item is delegated through the proxied
 * payment command service so channel reconciliation and state transitions keep
 * their own transaction boundary.
 */
@Service
public class RefundRecoveryServiceImpl implements RefundRecoveryService {

    private static final long REFUND_PROCESSING = 20L;
    private static final long REFUND_FAILED = 40L;
    private static final int BATCH_SIZE = 200;

    private final PayRefundTradeMapper refundTradeMapper;
    private final PaymentCommandService paymentCommandService;
    private final RefundQueryOrchestrator refundQueryOrchestrator;

    public RefundRecoveryServiceImpl(final PayRefundTradeMapper refundTradeMapper,
            final PaymentCommandService paymentCommandService,
            final RefundQueryOrchestrator refundQueryOrchestrator) {
        this.refundTradeMapper = refundTradeMapper;
        this.paymentCommandService = paymentCommandService;
        this.refundQueryOrchestrator = refundQueryOrchestrator;
    }

    @Override
    public int recover(final String idempotentKey) {
        if (!StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款恢复幂等键不能为空");
        }
        final List<PayRefundTrade> candidates = refundTradeMapper.selectRecoverableRefunds(BATCH_SIZE);
        int recovered = 0;
        for (final PayRefundTrade refund : candidates) {
            if (REFUND_PROCESSING == refund.getRefundStatus()) {
                refundQueryOrchestrator.queryRefund(refund.getRefundNo());
                recovered++;
            } else if (REFUND_FAILED == refund.getRefundStatus()) {
                paymentCommandService.retryRefund(refund.getAfterSaleId(),
                        idempotentKey + ":" + refund.getRefundNo());
                recovered++;
            }
        }
        return recovered;
    }
}
