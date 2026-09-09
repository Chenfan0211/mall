package com.mall.payment.service;

import com.mall.api.payment.dto.WechatPrepayDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.vo.WechatNotifyVO;
import com.mall.api.payment.vo.WechatPrepayRequestVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;

/** 默认实现，避免凭证缺失时误把模拟支付暴露到生产。 */
public class DisabledWechatPaymentGateway implements WechatPaymentGateway {
    private BusinessException unavailable() {
        return new BusinessException(CommonErrorCode.CONFLICT, "微信支付渠道未配置，禁止模拟支付");
    }
    @Override public WechatPrepayDTO createPrepay(final String payNo, final String openId,
            final WechatPrepayRequestVO request) { throw unavailable(); }
    @Override public PaymentCallbackVO query(final String payNo) { throw unavailable(); }
    @Override public PaymentCallbackVO verifyNotification(final WechatNotifyVO request) { throw unavailable(); }
    @Override public RefundNotification verifyRefundNotification(final WechatNotifyVO request) { throw unavailable(); }
}
