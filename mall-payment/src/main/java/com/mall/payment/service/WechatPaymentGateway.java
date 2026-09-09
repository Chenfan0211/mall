package com.mall.payment.service;

import com.mall.api.payment.dto.WechatPrepayDTO;
import com.mall.api.payment.vo.WechatPrepayRequestVO;
import com.mall.api.payment.vo.WechatNotifyVO;
import com.mall.api.payment.vo.PaymentCallbackVO;

/** 微信支付 v3 适配边界；真实 HTTP/证书实现由部署环境提供。 */
public interface WechatPaymentGateway {
    Long WECHAT_CHANNEL_TYPE = 1L;
    Long SANDBOX_WECHAT_CHANNEL_TYPE = 99L;
    String SANDBOX_CHANNEL_MODE = "SANDBOX";

    default Long channelType() {
        return WECHAT_CHANNEL_TYPE;
    }

    WechatPrepayDTO createPrepay(String payNo, String openId, WechatPrepayRequestVO request);

    /** @deprecated 生产接口必须使用订单路径，禁止客户端传 payNo/OpenID。 */
    @Deprecated
    default WechatPrepayDTO createPrepay(final WechatPrepayRequestVO request) {
        throw new UnsupportedOperationException("预支付必须通过订单路径提交");
    }
    PaymentCallbackVO query(String payNo);
    PaymentCallbackVO verifyNotification(WechatNotifyVO request);

    default RefundSubmission submitRefund(final RefundRequest request) {
        throw new UnsupportedOperationException("微信退款提交未配置");
    }

    default RefundSubmission queryRefund(final String refundNo) {
        throw new UnsupportedOperationException("微信退款查单未配置");
    }

    default RefundNotification verifyRefundNotification(WechatNotifyVO request) {
        throw new UnsupportedOperationException("微信退款通知未配置");
    }

    record RefundNotification(String refundNo, String channelRefundNo, boolean success, String failReason,
            String outTradeNo, java.math.BigDecimal refundAmount, String currency) {
        public RefundNotification(final String refundNo, final String channelRefundNo, final boolean success,
                final String failReason) {
            this(refundNo, channelRefundNo, success, failReason, null, null, null);
        }
    }

    record RefundRequest(String refundNo, String payNo, java.math.BigDecimal refundAmount,
            java.math.BigDecimal payAmount, String reason, String notifyUrl) { }

    record RefundSubmission(Status status, String channelRefundNo, String failReason) {
        public enum Status { SUCCESS, PROCESSING, FAILED }
        public static RefundSubmission success(final String channelRefundNo) {
            return new RefundSubmission(Status.SUCCESS, channelRefundNo, null);
        }
        public static RefundSubmission processing(final String channelRefundNo) {
            return new RefundSubmission(Status.PROCESSING, channelRefundNo, null);
        }
        public static RefundSubmission failed(final String reason) {
            return new RefundSubmission(Status.FAILED, null, reason);
        }
    }
}
