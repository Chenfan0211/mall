package com.mall.payment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.api.payment.dto.WechatPrepayDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.vo.WechatNotifyVO;
import com.mall.api.payment.vo.WechatPrepayRequestVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.payment.entity.PayTrade;
import com.mall.payment.mapper.PayTradeMapper;
import com.mall.payment.service.WechatPaymentGateway;
import com.wechat.pay.java.core.RSAAutoCertificateConfig;
import com.wechat.pay.java.core.notification.NotificationParser;
import com.wechat.pay.java.core.notification.RequestParam;
import com.wechat.pay.java.service.payments.jsapi.JsapiServiceExtension;
import com.wechat.pay.java.service.payments.jsapi.model.Amount;
import com.wechat.pay.java.service.payments.jsapi.model.Payer;
import com.wechat.pay.java.service.payments.jsapi.model.PrepayRequest;
import com.wechat.pay.java.service.payments.jsapi.model.PrepayWithRequestPaymentResponse;
import com.wechat.pay.java.service.payments.jsapi.model.QueryOrderByOutTradeNoRequest;
import com.wechat.pay.java.service.payments.model.Transaction;
import com.wechat.pay.java.service.refund.RefundService;
import com.wechat.pay.java.service.refund.model.CreateRequest;
import com.wechat.pay.java.service.refund.model.QueryByOutRefundNoRequest;
import com.wechat.pay.java.service.refund.model.Refund;
import com.wechat.pay.java.service.refund.model.AmountReq;
import java.math.BigDecimal;
import java.time.Instant;

/** Official WeChat Pay API v3 adapter. It is only created when all production credentials are configured. */
public final class WechatV3PaymentGateway implements WechatPaymentGateway {

    private final String appId;
    private final String merchantId;
    private final String notifyUrl;
    private final PayTradeMapper payTradeMapper;
    private final JsapiServiceExtension jsapiService;
    private final NotificationParser notificationParser;
    private final RefundService refundService;

    public WechatV3PaymentGateway(final String appId, final String merchantId,
            final String merchantSerialNumber, final String privateKeyPath, final String apiV3Key,
            final String notifyUrl, final PayTradeMapper payTradeMapper) {
        this.appId = appId;
        this.merchantId = merchantId;
        this.notifyUrl = notifyUrl;
        this.payTradeMapper = payTradeMapper;
        final RSAAutoCertificateConfig config = new RSAAutoCertificateConfig.Builder()
                .merchantId(merchantId)
                .merchantSerialNumber(merchantSerialNumber)
                .privateKeyFromPath(privateKeyPath)
                .apiV3Key(apiV3Key)
                .build();
        this.jsapiService = new JsapiServiceExtension.Builder().config(config).build();
        this.refundService = new RefundService.Builder().config(config).build();
        this.notificationParser = new NotificationParser(config);
    }

    @Override
    public RefundSubmission submitRefund(final RefundRequest request) {
        if (request == null || request.refundNo() == null || request.payNo() == null
                || request.refundAmount() == null || request.payAmount() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款请求参数不完整");
        }
        try {
            final CreateRequest create = new CreateRequest();
            create.setOutRefundNo(request.refundNo());
            create.setOutTradeNo(request.payNo());
            create.setReason(request.reason() == null ? "售后退款" : request.reason());
            create.setNotifyUrl(request.notifyUrl() == null ? notifyUrl : request.notifyUrl());
            final AmountReq amount = new AmountReq();
            amount.setRefund((long) request.refundAmount().movePointRight(2).intValueExact());
            amount.setTotal((long) request.payAmount().movePointRight(2).intValueExact());
            amount.setCurrency("CNY");
            create.setAmount(amount);
            return mapRefund(refundService.create(create));
        } catch (ArithmeticException exception) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款金额必须精确到分");
        } catch (RuntimeException exception) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信退款提交失败，可重试");
        }
    }

    @Override
    public RefundSubmission queryRefund(final String refundNo) {
        if (refundNo == null || refundNo.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款单号不能为空");
        }
        try {
            final QueryByOutRefundNoRequest request = new QueryByOutRefundNoRequest();
            request.setOutRefundNo(refundNo);
            return mapRefund(refundService.queryByOutRefundNo(request));
        } catch (RuntimeException exception) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信退款查单失败，可重试");
        }
    }

    private RefundSubmission mapRefund(final Refund refund) {
        if (refund == null || refund.getStatus() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信退款响应无效，可重试");
        }
        final String channelNo = refund.getRefundId();
        return switch (refund.getStatus()) {
            case SUCCESS -> RefundSubmission.success(channelNo);
            case PROCESSING -> RefundSubmission.processing(channelNo);
            case CLOSED, ABNORMAL -> RefundSubmission.failed(String.valueOf(refund.getStatus()));
        };
    }

    @Override
    public WechatPrepayDTO createPrepay(final String payNo, final String openId,
            final WechatPrepayRequestVO request) {
        final PayTrade trade = findTrade(payNo);
        if (trade.getPayAmount() == null || trade.getOrderNo() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "支付单金额或订单号异常");
        }
        final PrepayRequest prepayRequest = new PrepayRequest();
        prepayRequest.setAppid(appId);
        prepayRequest.setMchid(merchantId);
        prepayRequest.setDescription("社区团购订单 " + trade.getOrderNo());
        prepayRequest.setOutTradeNo(trade.getPayNo());
        prepayRequest.setNotifyUrl(notifyUrl);
        final Amount amount = new Amount();
        try {
            amount.setTotal(trade.getPayAmount().movePointRight(2).intValueExact());
        } catch (ArithmeticException exception) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "支付金额必须精确到分");
        }
        amount.setCurrency("CNY");
        prepayRequest.setAmount(amount);
        final Payer payer = new Payer();
        if (openId == null || openId.isBlank()) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前用户未绑定微信小程序身份");
        }
        payer.setOpenid(openId);
        prepayRequest.setPayer(payer);
        final PrepayWithRequestPaymentResponse response = jsapiService.prepayWithRequestPayment(prepayRequest);
        final WechatPrepayDTO result = new WechatPrepayDTO();
        result.setPayNo(trade.getPayNo());
        result.setPrepayId(response.getPackageVal());
        result.setAppId(response.getAppId());
        result.setTimeStamp(response.getTimeStamp());
        result.setNonceStr(response.getNonceStr());
        result.setPackageValue(response.getPackageVal());
        result.setSignType(response.getSignType());
        result.setPaySign(response.getPaySign());
        result.setPayAmount(trade.getPayAmount());
        return result;
    }

    @Override
    public PaymentCallbackVO query(final String payNo) {
        final QueryOrderByOutTradeNoRequest request = new QueryOrderByOutTradeNoRequest();
        request.setOutTradeNo(payNo);
        request.setMchid(merchantId);
        return toCallback(jsapiService.queryOrderByOutTradeNo(request));
    }

    @Override
    public PaymentCallbackVO verifyNotification(final WechatNotifyVO request) {
        try {
            final RequestParam param = new RequestParam.Builder()
                    .serialNumber(request.getSerialNo())
                    .signature(request.getSignature())
                    .timestamp(request.getTimestamp())
                    .nonce(request.getNonce())
                    .body(request.getBody())
                    .build();
            return toCallback(notificationParser.parse(param, Transaction.class));
        } catch (RuntimeException exception) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信支付通知验签或解密失败");
        }
    }

    @Override
    public com.mall.payment.service.WechatPaymentGateway.RefundNotification verifyRefundNotification(final WechatNotifyVO request) {
        try {
            final RequestParam param = new RequestParam.Builder()
                    .serialNumber(request.getSerialNo())
                    .signature(request.getSignature())
                    .timestamp(request.getTimestamp())
                    .nonce(request.getNonce())
                    .body(request.getBody())
                    .build();
            final com.wechat.pay.java.service.refund.model.RefundNotification notification =
                    notificationParser.parse(param, com.wechat.pay.java.service.refund.model.RefundNotification.class);
            if (notification == null || notification.getOutRefundNo() == null || notification.getRefundId() == null
                    || notification.getOutTradeNo() == null || notification.getAmount() == null
                    || notification.getAmount().getRefund() == null || notification.getAmount().getCurrency() == null) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "微信退款通知缺少退款单号");
            }
            final boolean success = notification != null
                    && notification.getRefundStatus() == com.wechat.pay.java.service.refund.model.Status.SUCCESS;
            final String reason = notification == null || success ? null : String.valueOf(notification.getRefundStatus());
            final com.wechat.pay.java.service.refund.model.Amount amount = notification.getAmount();
            final BigDecimal refundAmount = amount == null || amount.getRefund() == null
                    ? null : BigDecimal.valueOf(amount.getRefund(), 2);
            final String currency = amount == null ? null : amount.getCurrency();
            return new com.mall.payment.service.WechatPaymentGateway.RefundNotification(
                    notification.getOutRefundNo(), notification.getRefundId(), success, reason,
                    notification.getOutTradeNo(), refundAmount, currency);
        } catch (RuntimeException exception) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信退款通知验签或解密失败");
        }
    }

    private PayTrade findTrade(final String payNo) {
        final PayTrade trade = payTradeMapper.selectOne(new LambdaQueryWrapper<PayTrade>()
                .eq(PayTrade::getPayNo, payNo));
        if (trade == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "支付单不存在");
        }
        return trade;
    }

    private PaymentCallbackVO toCallback(final Transaction transaction) {
        if (transaction == null || transaction.getOutTradeNo() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信支付响应缺少订单号");
        }
        final PaymentCallbackVO callback = new PaymentCallbackVO();
        if (!merchantId.equals(transaction.getMchid()) || !appId.equals(transaction.getAppid())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信支付通知商户或应用不匹配");
        }
        if (transaction.getAmount() == null || transaction.getAmount().getTotal() == null
                || transaction.getAmount().getCurrency() == null
                || !"CNY".equalsIgnoreCase(transaction.getAmount().getCurrency())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信支付通知金额或币种无效");
        }
        callback.setPayNo(transaction.getOutTradeNo());
        callback.setChannelTradeNo(transaction.getTransactionId());
        callback.setTradeStatus(mapStatus(transaction.getTradeState()));
        callback.setPayAmount(BigDecimal.valueOf(transaction.getAmount().getTotal(), 2));
        callback.setFailReason(transaction.getTradeStateDesc());
        callback.setTimestamp(Instant.now().getEpochSecond());
        return callback;
    }

    private long mapStatus(final Transaction.TradeStateEnum state) {
        if (state == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信支付响应缺少交易状态，可重试查单");
        }
        return switch (state) {
            case SUCCESS, REFUND -> 30L;
            case NOTPAY, ACCEPT -> 10L;
            case USERPAYING -> 20L;
            case CLOSED, REVOKED -> 50L;
            case PAYERROR -> 40L;
            default -> throw new BusinessException(CommonErrorCode.CONFLICT,
                    "微信支付响应包含未知交易状态，可重试查单");
        };
    }
}
