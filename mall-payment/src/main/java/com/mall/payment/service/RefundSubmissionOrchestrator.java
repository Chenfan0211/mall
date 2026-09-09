package com.mall.payment.service;

import com.mall.api.payment.dto.RefundTradeDTO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 在两个本地短事务之间调用微信退款渠道。 */
@Service
public class RefundSubmissionOrchestrator {

    private final RefundSubmissionStateService stateService;
    private final WechatPaymentGateway wechatPaymentGateway;

    public RefundSubmissionOrchestrator(final RefundSubmissionStateService stateService,
            final WechatPaymentGateway wechatPaymentGateway) {
        this.stateService = stateService;
        this.wechatPaymentGateway = wechatPaymentGateway;
    }

    public RefundTradeDTO submitRefund(final Long refundId) {
        final RefundSubmissionStateService.SubmissionClaim claim = stateService.claim(refundId);
        if (!claim.shouldSubmit()) {
            return channelResponse(claim.current());
        }
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("禁止在数据库事务中调用微信退款渠道");
        }
        final WechatPaymentGateway.RefundSubmission submission =
                wechatPaymentGateway.submitRefund(claim.request());
        if (submission == null || submission.status() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信退款响应无效，请通过查单确认");
        }
        if (submission.status() == WechatPaymentGateway.RefundSubmission.Status.SUCCESS
                && (submission.channelRefundNo() == null || submission.channelRefundNo().isBlank())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信退款成功响应缺少渠道流水号，请通过查单确认");
        }
        return channelResponse(stateService.applyResult(refundId, submission));
    }

    private RefundTradeDTO channelResponse(final RefundTradeDTO result) {
        if (result != null && WechatPaymentGateway.SANDBOX_WECHAT_CHANNEL_TYPE.equals(wechatPaymentGateway.channelType())) {
            result.setEnvironmentMode("SANDBOX");
        }
        return result;
    }
}
