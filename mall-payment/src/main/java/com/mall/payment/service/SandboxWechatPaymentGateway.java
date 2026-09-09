package com.mall.payment.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.api.payment.dto.WechatPrepayDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.vo.WechatNotifyVO;
import com.mall.api.payment.vo.WechatPrepayRequestVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.payment.entity.PayTrade;
import com.mall.payment.mapper.PayTradeMapper;
import java.time.Instant;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Sandbox 专用的确定性微信支付通道，不调用外部支付平台。 */
@Component
@Profile("sandbox")
public final class SandboxWechatPaymentGateway implements WechatPaymentGateway {

    private static final String SANDBOX_OPEN_ID_PREFIX = "sandbox:";
    private static final String SANDBOX_TRADE_PREFIX = "SBX-";
    private static final String SANDBOX_REFUND_PREFIX = "SBX-RF-";
    private final PayTradeMapper payTradeMapper;

    public SandboxWechatPaymentGateway(final PayTradeMapper payTradeMapper) {
        this.payTradeMapper = payTradeMapper;
    }

    @Override
    public Long channelType() {
        return SANDBOX_WECHAT_CHANNEL_TYPE;
    }

    @Override
    public WechatPrepayDTO createPrepay(final String payNo, final String openId,
            final WechatPrepayRequestVO request) {
        if (!StringUtils.hasText(openId) || !openId.startsWith(SANDBOX_OPEN_ID_PREFIX)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前用户未绑定 Sandbox 微信身份");
        }
        final PayTrade trade = findSandboxTrade(payNo);
        final WechatPrepayDTO result = new WechatPrepayDTO();
        result.setPayNo(trade.getPayNo());
        result.setPrepayId("sandbox:" + trade.getPayNo());
        result.setAppId("sandbox-mini-app");
        result.setTimeStamp("0");
        result.setNonceStr("sandbox-" + trade.getPayNo());
        result.setPackageValue("sandbox_pay_no=" + trade.getPayNo());
        result.setSignType(SANDBOX_CHANNEL_MODE);
        result.setPaySign(SANDBOX_CHANNEL_MODE);
        result.setPayAmount(trade.getPayAmount());
        result.setChannelMode(SANDBOX_CHANNEL_MODE);
        return result;
    }

    @Override
    public PaymentCallbackVO query(final String payNo) {
        final PayTrade trade = findSandboxTrade(payNo);
        final PaymentCallbackVO result = new PaymentCallbackVO();
        result.setPayNo(trade.getPayNo());
        result.setTradeStatus(trade.getTradeStatus());
        result.setChannelTradeNo(SANDBOX_TRADE_PREFIX + trade.getPayNo());
        result.setPayAmount(trade.getPayAmount());
        result.setFailReason(trade.getFailReason());
        result.setTimestamp(Instant.now().getEpochSecond());
        return result;
    }

    @Override
    public PaymentCallbackVO verifyNotification(final WechatNotifyVO request) {
        throw new BusinessException(CommonErrorCode.CONFLICT, "Sandbox 不接收微信支付通知");
    }

    @Override
    public RefundSubmission submitRefund(final RefundRequest request) {
        if (request == null || !StringUtils.hasText(request.refundNo())
                || !StringUtils.hasText(request.payNo()) || request.refundAmount() == null
                || request.payAmount() == null || request.refundAmount().signum() <= 0
                || request.refundAmount().compareTo(request.payAmount()) > 0) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "Sandbox 退款请求无效");
        }
        return RefundSubmission.success(SANDBOX_REFUND_PREFIX + request.refundNo());
    }

    @Override
    public RefundSubmission queryRefund(final String refundNo) {
        if (!StringUtils.hasText(refundNo)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款单号不能为空");
        }
        return RefundSubmission.success(SANDBOX_REFUND_PREFIX + refundNo);
    }

    private PayTrade findSandboxTrade(final String payNo) {
        if (!StringUtils.hasText(payNo)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "支付单号不能为空");
        }
        final PayTrade trade = payTradeMapper.selectOne(new LambdaQueryWrapper<PayTrade>()
                .eq(PayTrade::getPayNo, payNo));
        if (trade == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "支付单不存在");
        }
        if (!SANDBOX_WECHAT_CHANNEL_TYPE.equals(trade.getChannelType())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "支付单不属于 Sandbox 通道");
        }
        return trade;
    }
}
