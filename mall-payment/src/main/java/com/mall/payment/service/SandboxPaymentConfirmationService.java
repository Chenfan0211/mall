package com.mall.payment.service;

import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.vo.SandboxPaymentConfirmVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.security.CurrentUser;
import com.mall.payment.convert.PaymentConvert;
import com.mall.payment.entity.PayTrade;
import com.mall.payment.mapper.PayTradeMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Sandbox 人工确认入口，仅构造已验证回调并复用支付状态机。 */
@Service
@Profile("sandbox")
public class SandboxPaymentConfirmationService {

    private static final Long TRADE_WAIT = 10L;
    private static final Long TRADE_PROCESSING = 20L;
    private static final Long TRADE_SUCCESS = 30L;
    private static final String SANDBOX_TRADE_PREFIX = "SBX-";

    private final PayTradeMapper payTradeMapper;
    private final PaymentCommandService paymentCommandService;
    private final PaymentConvert paymentConvert;

    public SandboxPaymentConfirmationService(final PayTradeMapper payTradeMapper,
            final PaymentCommandService paymentCommandService, final PaymentConvert paymentConvert) {
        this.payTradeMapper = payTradeMapper;
        this.paymentCommandService = paymentCommandService;
        this.paymentConvert = paymentConvert;
    }

    @Transactional
    public PaymentTradeDTO confirm(final Long orderId, final String payNo,
            final SandboxPaymentConfirmVO request) {
        if (orderId == null || !StringUtils.hasText(payNo) || request == null
                || !StringUtils.hasText(request.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "Sandbox 支付确认参数不完整");
        }
        final Long userId = CurrentUser.requireId();
        final PayTrade trade = payTradeMapper.selectByOrderAndPayNoAndUserIdForUpdate(orderId, payNo, userId);
        if (trade == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "支付单不存在");
        }
        if (!WechatPaymentGateway.SANDBOX_WECHAT_CHANNEL_TYPE.equals(trade.getChannelType())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "支付单不属于 Sandbox 通道");
        }
        if (TRADE_SUCCESS.equals(trade.getTradeStatus())) {
            if (!request.getIdempotentKey().equals(trade.getSandboxConfirmKey())) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "Sandbox 支付已由其他幂等请求确认");
            }
            return sandboxResponse(paymentConvert.toPaymentTradeDTO(trade));
        }
        if (!TRADE_WAIT.equals(trade.getTradeStatus()) && !TRADE_PROCESSING.equals(trade.getTradeStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前支付单状态不能确认");
        }
        if (trade.getPayAmount() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "支付单金额异常");
        }
        try {
            if (payTradeMapper.claimSandboxConfirmation(trade.getId(), request.getIdempotentKey()) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "Sandbox 支付确认请求已被其他幂等键占用");
            }
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "Sandbox 支付确认幂等键已被其他支付单使用");
        }
        final PaymentCallbackVO callback = new PaymentCallbackVO();
        callback.setPayNo(trade.getPayNo());
        callback.setChannelTradeNo(SANDBOX_TRADE_PREFIX + trade.getPayNo());
        callback.setTradeStatus(TRADE_SUCCESS);
        callback.setPayAmount(trade.getPayAmount());
        return sandboxResponse(paymentCommandService.handleVerifiedCallback(callback));
    }

    private PaymentTradeDTO sandboxResponse(final PaymentTradeDTO result) {
        if (result != null) {
            result.setEnvironmentMode("SANDBOX");
        }
        return result;
    }
}
