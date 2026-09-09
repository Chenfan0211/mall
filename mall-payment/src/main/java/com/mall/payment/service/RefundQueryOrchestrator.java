package com.mall.payment.service;

import com.mall.api.payment.dto.RefundTradeDTO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 在两个本地短事务之间执行微信退款查单。 */
@Service
public class RefundQueryOrchestrator {

    private final RefundSubmissionStateService stateService;
    private final WechatPaymentGateway wechatPaymentGateway;

    public RefundQueryOrchestrator(final RefundSubmissionStateService stateService,
            final WechatPaymentGateway wechatPaymentGateway) {
        this.stateService = stateService;
        this.wechatPaymentGateway = wechatPaymentGateway;
    }

    public RefundTradeDTO queryRefund(final String refundNo) {
        final RefundSubmissionStateService.RefundQueryClaim claim = stateService.prepareQuery(refundNo);
        if (!claim.shouldQuery()) {
            return channelResponse(claim.current());
        }
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("禁止在数据库事务中调用微信退款查单渠道");
        }
        final WechatPaymentGateway.RefundSubmission submission = wechatPaymentGateway.queryRefund(refundNo);
        if (submission == null || submission.status() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信退款查单响应无效，可重试");
        }
        if (submission.status() == WechatPaymentGateway.RefundSubmission.Status.SUCCESS
                && (submission.channelRefundNo() == null || submission.channelRefundNo().isBlank())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信退款查单成功响应缺少渠道流水号，可重试");
        }
        return channelResponse(stateService.applyResult(claim.refundId(), submission));
    }

    private RefundTradeDTO channelResponse(final RefundTradeDTO result) {
        if (result != null && WechatPaymentGateway.SANDBOX_WECHAT_CHANNEL_TYPE.equals(wechatPaymentGateway.channelType())) {
            result.setEnvironmentMode("SANDBOX");
        }
        return result;
    }
}
