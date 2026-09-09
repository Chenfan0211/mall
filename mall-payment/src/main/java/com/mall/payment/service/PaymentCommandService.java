package com.mall.payment.service;

import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.dto.RefundTradeDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.vo.RefundExecuteVO;
import com.mall.api.payment.vo.RefundCreateVO;

public interface PaymentCommandService {

    PaymentTradeDTO handleCallback(PaymentCallbackVO request);

    /** 由微信 v3 SDK 完成验签/解密后的回调，禁止外部直接调用。 */
    default PaymentTradeDTO handleVerifiedCallback(PaymentCallbackVO request) {
        return handleCallback(request);
    }

    RefundTradeDTO handleRefundCallback(String refundNo, String channelRefundNo, boolean success, String failReason);

    default RefundTradeDTO handleRefundCallback(final String refundNo, final String channelRefundNo,
            final boolean success, final String failReason, final String outTradeNo,
            final java.math.BigDecimal refundAmount, final String currency) {
        return handleRefundCallback(refundNo, channelRefundNo, success, failReason);
    }

    PaymentTradeDTO cancel(String payNo, String idempotentKey);

    /** 订单超时事件驱动的支付单关闭；不负责释放库存，避免跨领域重复副作用。 */
    void closeForOrderTimeout(String orderNo);

    RefundTradeDTO executeRefund(Long refundId, RefundExecuteVO request);

    RefundTradeDTO createRefund(RefundCreateVO request);

    RefundTradeDTO retryRefund(Long afterSaleId, String idempotentKey);
}
