package com.mall.payment.service;

import com.mall.api.payment.dto.RefundTradeDTO;

/** 微信退款提交的本地短事务边界。 */
public interface RefundSubmissionStateService {

    SubmissionClaim claim(Long refundId);

    RefundQueryClaim prepareQuery(String refundNo);

    RefundTradeDTO applyResult(Long refundId, WechatPaymentGateway.RefundSubmission submission);

    record SubmissionClaim(boolean shouldSubmit, RefundTradeDTO current,
            WechatPaymentGateway.RefundRequest request) {

        public static SubmissionClaim claimed(final RefundTradeDTO current,
                final WechatPaymentGateway.RefundRequest request) {
            return new SubmissionClaim(true, current, request);
        }

        public static SubmissionClaim alreadyClaimed(final RefundTradeDTO current) {
            return new SubmissionClaim(false, current, null);
        }
    }

    record RefundQueryClaim(boolean shouldQuery, Long refundId, RefundTradeDTO current) {

        public static RefundQueryClaim queryable(final Long refundId, final RefundTradeDTO current) {
            return new RefundQueryClaim(true, refundId, current);
        }

        public static RefundQueryClaim alreadyResolved(final RefundTradeDTO current) {
            return new RefundQueryClaim(false, null, current);
        }
    }
}
