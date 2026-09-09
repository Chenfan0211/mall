package com.mall.payment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.dto.RefundTradeDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.vo.RefundExecuteVO;
import com.mall.api.payment.vo.RefundCreateVO;
import com.mall.api.payment.event.PaymentSuccessEvent;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.payment.convert.PaymentConvert;
import com.mall.payment.entity.PayFundFlow;
import com.mall.payment.entity.PayRefundTrade;
import com.mall.payment.entity.PayTrade;
import com.mall.payment.mapper.PayFundFlowMapper;
import com.mall.payment.mapper.PayRefundTradeMapper;
import com.mall.payment.mapper.PayTradeMapper;
import com.mall.payment.service.PaymentCommandService;
import com.mall.payment.service.OrderPaymentGateway;
import com.mall.payment.service.InventoryReleaseGateway;
import com.mall.payment.service.PaymentChannelVerifier;
import com.mall.payment.service.RefundSubmissionStateService;
import com.mall.payment.service.WechatPaymentGateway;
import com.mall.payment.service.impl.HmacPaymentChannelVerifier;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.HashMap;
import java.util.LinkedHashMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;

@Service
@Transactional
public class PaymentCommandServiceImpl implements PaymentCommandService, RefundSubmissionStateService {

    private static final Long TRADE_WAIT = 10L;
    private static final Long TRADE_PROCESSING = 20L;
    private static final Long TRADE_SUCCESS = 30L;
    private static final Long TRADE_FAILED = 40L;
    private static final Long TRADE_CLOSED = 50L;
    private static final Long REFUND_WAIT = 10L;
    private static final Long REFUND_PROCESSING = 20L;
    private static final Long REFUND_SUCCESS = 30L;
    private static final Long REFUND_FAILED = 40L;

    private final PayTradeMapper payTradeMapper;
    private final PayRefundTradeMapper refundTradeMapper;
    private final PayFundFlowMapper fundFlowMapper;
    private final PaymentConvert paymentConvert;
    private final OrderPaymentGateway orderPaymentGateway;
    private final InventoryReleaseGateway inventoryReleaseGateway;
    private ApplicationEventPublisher eventPublisher;
    private final OutboxPublisher outboxPublisher;
    private PaymentChannelVerifier paymentChannelVerifier = new HmacPaymentChannelVerifier("");
    private boolean callbackRequireSignature;
    /** Test-only compatibility is opt-in; production must never inherit it from field defaults. */
    private boolean testProfile;
    private boolean syncMarkPaidEnabled;
    private WechatPaymentGateway wechatPaymentGateway;

    public PaymentCommandServiceImpl(
            final PayTradeMapper payTradeMapper,
            final PayRefundTradeMapper refundTradeMapper,
            final PayFundFlowMapper fundFlowMapper,
            final PaymentConvert paymentConvert,
            final OrderPaymentGateway orderPaymentGateway,
            final InventoryReleaseGateway inventoryReleaseGateway,
            final OutboxPublisher outboxPublisher) {
        this.payTradeMapper = payTradeMapper;
        this.refundTradeMapper = refundTradeMapper;
        this.fundFlowMapper = fundFlowMapper;
        this.paymentConvert = paymentConvert;
        this.orderPaymentGateway = orderPaymentGateway;
        this.inventoryReleaseGateway = inventoryReleaseGateway;
        this.outboxPublisher = outboxPublisher;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setEventPublisher(final ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setPaymentChannelVerifier(final PaymentChannelVerifier paymentChannelVerifier) {
        if (paymentChannelVerifier != null) {
            this.paymentChannelVerifier = paymentChannelVerifier;
        }
    }

    @org.springframework.beans.factory.annotation.Value("${payment.callback.require-signature:false}")
    public void setCallbackRequireSignature(final boolean callbackRequireSignature) {
        this.callbackRequireSignature = callbackRequireSignature;
    }

    @org.springframework.beans.factory.annotation.Value("${payment.callback.test-profile:false}")
    public void setTestProfile(final boolean testProfile) {
        this.testProfile = testProfile;
    }

    @org.springframework.beans.factory.annotation.Value("${payment.callback.sync-mark-paid-enabled:false}")
    public void setSyncMarkPaidEnabled(final boolean enabled) {
        this.syncMarkPaidEnabled = enabled;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setWechatPaymentGateway(final WechatPaymentGateway gateway) {
        this.wechatPaymentGateway = gateway;
    }

    public void setCallbackSecurity(final boolean requireSignature, final boolean testProfile,
            final PaymentChannelVerifier verifier) {
        this.callbackRequireSignature = requireSignature;
        this.testProfile = testProfile;
        setPaymentChannelVerifier(verifier);
    }

    @Override
    public PaymentTradeDTO handleCallback(final PaymentCallbackVO request) {
        return handleCallbackInternal(request, false);
    }

    @Override
    public PaymentTradeDTO handleVerifiedCallback(final PaymentCallbackVO request) {
        return handleCallbackInternal(request, true);
    }

    private PaymentTradeDTO handleCallbackInternal(final PaymentCallbackVO request, final boolean channelVerified) {
        validateCallback(request);
        PayTrade trade = payTradeMapper.selectByPayNoForUpdate(request.getPayNo());
        // 仅测试 profile 允许兼容旧的 mock mapper；生产绝不回退到无锁查询。
        if (trade == null && testProfile) {
            trade = payTradeMapper.selectOne(new LambdaQueryWrapper<PayTrade>()
                    .eq(PayTrade::getPayNo, request.getPayNo()));
        }
        if (trade == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "支付单不存在");
        }
        if (!channelVerified) {
            if (callbackRequireSignature) {
                if (!paymentChannelVerifier.verify(request)) {
                    throw new BusinessException(CommonErrorCode.CONFLICT, "支付回调验签失败或已过期");
                }
            } else if (!testProfile) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "非测试环境禁止模拟支付回调");
            }
        }
        if (request.getPayAmount() != null && (trade.getPayAmount() == null
                || trade.getPayAmount().compareTo(request.getPayAmount()) != 0)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "支付回调金额不匹配");
        }
        if (Objects.equals(trade.getTradeStatus(), request.getTradeStatus())
                && StringUtils.hasText(trade.getChannelTradeNo())
                && trade.getChannelTradeNo().equals(request.getChannelTradeNo())) {
            return paymentConvert.toPaymentTradeDTO(trade);
        }
        // A provider may repeat a terminal notification with a refreshed channel
        // transaction reference. Never mutate the terminal trade or emit another
        // flow/event; the stored terminal state is the authoritative response.
        if (!TRADE_WAIT.equals(trade.getTradeStatus()) && !TRADE_PROCESSING.equals(trade.getTradeStatus())
                && Objects.equals(trade.getTradeStatus(), request.getTradeStatus())) {
            return paymentConvert.toPaymentTradeDTO(trade);
        }
        if (!TRADE_WAIT.equals(trade.getTradeStatus()) && !TRADE_PROCESSING.equals(trade.getTradeStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "支付单已进入终态，不能重复回调");
        }
        if (!TRADE_SUCCESS.equals(request.getTradeStatus())
                && !TRADE_FAILED.equals(request.getTradeStatus())
                && !TRADE_CLOSED.equals(request.getTradeStatus())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "不支持的支付回调状态");
        }
        final LocalDateTime now = LocalDateTime.now();
        trade.setTradeStatus(request.getTradeStatus());
        trade.setChannelTradeNo(request.getChannelTradeNo());
        trade.setFailReason(TRADE_FAILED.equals(request.getTradeStatus()) ? request.getFailReason() : null);
        if (TRADE_SUCCESS.equals(request.getTradeStatus())) {
            trade.setPayTime(now);
        }
        trade.setUpdateTime(now);
        payTradeMapper.updateById(trade);
        if (TRADE_SUCCESS.equals(request.getTradeStatus())) {
            insertPayFlow(trade, now);
            if (eventPublisher != null) {
                final PaymentSuccessEvent event = new PaymentSuccessEvent();
                event.setMsgId("PAY-" + trade.getPayNo() + "-SUCCESS");
                event.setTraceId(request.getChannelTradeNo());
                event.setPayNo(trade.getPayNo());
                event.setOrderNo(trade.getOrderNo());
                event.setAmount(trade.getPayAmount());
                event.setOccurredAt(now);
                eventPublisher.publishEvent(event);
            }
            // Production order progression is driven by PAYMENT_SUCCESS consumption.
            // Synchronous callback is retained only for legacy test-profile fixtures.
            if (syncMarkPaidEnabled && testProfile && orderPaymentGateway != null) {
                orderPaymentGateway.markPaid(trade.getOrderNo(), trade.getPayNo(), "PAY_CALLBACK_" + trade.getPayNo());
            }
            enqueuePaymentSuccess(trade, request, now);
        }
        return paymentConvert.toPaymentTradeDTO(trade);
    }

    @Override
    public RefundTradeDTO handleRefundCallback(final String refundNo, final String channelRefundNo,
            final boolean success, final String failReason) {
        return handleRefundCallback(refundNo, channelRefundNo, success, failReason, null, null, null);
    }

    @Override
    public RefundTradeDTO handleRefundCallback(final String refundNo, final String channelRefundNo,
            final boolean success, final String failReason, final String outTradeNo,
            final BigDecimal callbackRefundAmount, final String currency) {
        if (!StringUtils.hasText(refundNo)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款单号不能为空");
        }
        if (success && !StringUtils.hasText(channelRefundNo)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "渠道退款流水号不能为空");
        }
        final PayRefundTrade refund = refundTradeMapper.selectByRefundNoForUpdate(refundNo);
        if (refund == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "退款单不存在");
        }
        final PayTrade payTrade = payTradeMapper.selectByPayNoForUpdate(refund.getPayNo());
        if (payTrade == null || !StringUtils.hasText(refund.getPayNo())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款原支付单不存在");
        }
        if (StringUtils.hasText(outTradeNo) && !outTradeNo.equals(payTrade.getPayNo())
                && !outTradeNo.equals(payTrade.getOrderNo())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款通知原交易号不匹配");
        }
        if (callbackRefundAmount != null && (refund.getRefundAmount() == null
                || refund.getRefundAmount().compareTo(callbackRefundAmount) != 0)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款通知金额不匹配");
        }
        if (StringUtils.hasText(currency) && !"CNY".equalsIgnoreCase(currency)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款通知币种不匹配");
        }
        if (REFUND_SUCCESS.equals(refund.getRefundStatus()) || REFUND_FAILED.equals(refund.getRefundStatus())) {
            return paymentConvert.toRefundTradeDTO(refund);
        }
        final long nextStatus = success ? REFUND_SUCCESS : REFUND_FAILED;
        final LocalDateTime now = LocalDateTime.now();
        final String resolvedReason = success ? null : (StringUtils.hasText(failReason) ? failReason : "渠道退款失败");
        if (refundTradeMapper.updateStatusIfActive(refund.getId(), nextStatus,
                channelRefundNo, resolvedReason, now) != 1) {
            final PayRefundTrade current = refundTradeMapper.selectByRefundNoForUpdate(refundNo);
            return paymentConvert.toRefundTradeDTO(current == null ? refund : current);
        }
        refund.setRefundStatus(nextStatus);
        refund.setChannelRefundNo(channelRefundNo);
        refund.setFailReason(resolvedReason);
        refund.setRefundTime(success ? now : null);
        refund.setUpdateTime(now);
        if (success) {
            insertRefundFlow(refund, now);
            enqueueRefundSuccess(refund, now);
        }
        return paymentConvert.toRefundTradeDTO(refund);
    }

    @Override
    public PaymentTradeDTO cancel(final String payNo, final String idempotentKey) {
        if (!StringUtils.hasText(payNo) || !StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "支付单号和幂等键不能为空");
        }
        final PayTrade trade = payTradeMapper.selectByPayNoForUpdate(payNo);
        if (trade == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "支付单不存在");
        }
        if (TRADE_CLOSED.equals(trade.getTradeStatus())) {
            return paymentConvert.toPaymentTradeDTO(trade);
        }
        if (!TRADE_WAIT.equals(trade.getTradeStatus()) && !TRADE_PROCESSING.equals(trade.getTradeStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前支付状态不能取消");
        }
        trade.setTradeStatus(TRADE_CLOSED);
        trade.setUpdateTime(LocalDateTime.now());
        payTradeMapper.updateById(trade);
        enqueueInventoryReleaseRequested(trade, idempotentKey, trade.getUpdateTime());
        return paymentConvert.toPaymentTradeDTO(trade);
    }

    @Override
    public void closeForOrderTimeout(final String orderNo) {
        if (!StringUtils.hasText(orderNo)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单号不能为空");
        }
        final PayTrade trade = payTradeMapper.selectByOrderNoForUpdate(orderNo);
        if (trade == null || TRADE_CLOSED.equals(trade.getTradeStatus())
                || TRADE_FAILED.equals(trade.getTradeStatus())) {
            return;
        }
        if (TRADE_SUCCESS.equals(trade.getTradeStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "已支付成功的支付单不能按订单超时关闭");
        }
        if (!TRADE_WAIT.equals(trade.getTradeStatus()) && !TRADE_PROCESSING.equals(trade.getTradeStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前支付状态不能按订单超时关闭");
        }
        trade.setTradeStatus(TRADE_CLOSED);
        trade.setUpdateTime(LocalDateTime.now());
        payTradeMapper.updateById(trade);
    }

    @Override
    public SubmissionClaim claim(final Long refundId) {
        if (refundId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款单ID不能为空");
        }
        final PayRefundTrade refund = refundTradeMapper.selectByIdForUpdate(refundId);
        if (refund == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "退款单不存在");
        }
        if (!REFUND_WAIT.equals(refund.getRefundStatus())) {
            return SubmissionClaim.alreadyClaimed(paymentConvert.toRefundTradeDTO(refund));
        }
        final PayTrade payTrade = payTradeMapper.selectByPayNoForUpdate(refund.getPayNo());
        validateRefundSubmission(refund, payTrade);
        final LocalDateTime now = LocalDateTime.now();
        if (refundTradeMapper.claimWaitingForSubmission(refundId, now) != 1) {
            final PayRefundTrade current = refundTradeMapper.selectById(refundId);
            if (current == null) {
                throw new BusinessException(CommonErrorCode.NOT_FOUND, "退款单不存在");
            }
            return SubmissionClaim.alreadyClaimed(paymentConvert.toRefundTradeDTO(current));
        }
        refund.setRefundStatus(REFUND_PROCESSING);
        refund.setFailReason(null);
        refund.setUpdateTime(now);
        return SubmissionClaim.claimed(paymentConvert.toRefundTradeDTO(refund),
                new WechatPaymentGateway.RefundRequest(refund.getRefundNo(), refund.getPayNo(),
                        refund.getRefundAmount(), payTrade.getPayAmount(), "售后退款", null));
    }

    @Override
    public RefundQueryClaim prepareQuery(final String refundNo) {
        if (!StringUtils.hasText(refundNo)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款单号不能为空");
        }
        final PayRefundTrade refund = refundTradeMapper.selectByRefundNoForUpdate(refundNo);
        if (refund == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "退款单不存在");
        }
        final RefundTradeDTO current = paymentConvert.toRefundTradeDTO(refund);
        if (REFUND_PROCESSING.equals(refund.getRefundStatus())) {
            return RefundQueryClaim.queryable(refund.getId(), current);
        }
        if (REFUND_SUCCESS.equals(refund.getRefundStatus()) || REFUND_FAILED.equals(refund.getRefundStatus())) {
            return RefundQueryClaim.alreadyResolved(current);
        }
        throw new BusinessException(CommonErrorCode.CONFLICT, "当前退款状态不能执行渠道查单");
    }

    @Override
    public RefundTradeDTO applyResult(final Long refundId,
            final WechatPaymentGateway.RefundSubmission submission) {
        if (refundId == null || submission == null || submission.status() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款结果参数不完整");
        }
        final PayRefundTrade refund = refundTradeMapper.selectByIdForUpdate(refundId);
        if (refund == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "退款单不存在");
        }
        if (REFUND_SUCCESS.equals(refund.getRefundStatus()) || REFUND_FAILED.equals(refund.getRefundStatus())) {
            return paymentConvert.toRefundTradeDTO(refund);
        }
        if (!REFUND_PROCESSING.equals(refund.getRefundStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款单未进入渠道处理中状态");
        }
        final Long nextStatus = switch (submission.status()) {
            case SUCCESS -> REFUND_SUCCESS;
            case PROCESSING -> REFUND_PROCESSING;
            case FAILED -> REFUND_FAILED;
        };
        if (REFUND_SUCCESS.equals(nextStatus) && !StringUtils.hasText(submission.channelRefundNo())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "渠道退款流水号不能为空");
        }
        final String failReason = REFUND_FAILED.equals(nextStatus)
                ? (StringUtils.hasText(submission.failReason()) ? submission.failReason() : "渠道退款失败")
                : null;
        final LocalDateTime now = LocalDateTime.now();
        if (refundTradeMapper.updateStatusIfActive(refundId, nextStatus,
                submission.channelRefundNo(), failReason, now) != 1) {
            final PayRefundTrade current = refundTradeMapper.selectById(refundId);
            return paymentConvert.toRefundTradeDTO(current == null ? refund : current);
        }
        refund.setRefundStatus(nextStatus);
        refund.setChannelRefundNo(submission.channelRefundNo());
        refund.setFailReason(failReason);
        refund.setRefundTime(REFUND_SUCCESS.equals(nextStatus) ? now : null);
        refund.setUpdateTime(now);
        if (REFUND_SUCCESS.equals(nextStatus)) {
            insertRefundFlow(refund, now);
            enqueueRefundSuccess(refund, now);
        }
        return paymentConvert.toRefundTradeDTO(refund);
    }

    @Override
    public RefundTradeDTO executeRefund(final Long refundId, final RefundExecuteVO request) {
        if (refundId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款单ID不能为空");
        }
        if (!testProfile) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "生产退款必须由退款提交编排器执行");
        }
        final PayRefundTrade initialRefund = refundTradeMapper.selectById(refundId);
        if (initialRefund == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "退款单不存在");
        }
        final PayTrade payTrade = payTradeMapper.selectByPayNoForUpdate(initialRefund.getPayNo());
        if (payTrade == null || payTrade.getPayAmount() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "原支付单不存在或金额异常");
        }
        if (!TRADE_SUCCESS.equals(payTrade.getTradeStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "原支付单尚未支付成功");
        }
        final PayRefundTrade refund = refundTradeMapper.selectById(refundId);
        if (refund == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "退款单不存在");
        }
        if (REFUND_SUCCESS.equals(refund.getRefundStatus())) {
            return paymentConvert.toRefundTradeDTO(refund);
        }
        if (refund.getRefundAmount() == null || refund.getRefundAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款金额必须大于0");
        }
        if (refund.getOrderItemId() == null || refund.getRefundQty() == null || refund.getRefundQty() <= 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款订单商品和数量不能为空");
        }
        final List<PayRefundTrade> successfulRefunds = refundTradeMapper.selectList(new LambdaQueryWrapper<PayRefundTrade>()
                .eq(PayRefundTrade::getPayNo, refund.getPayNo())
                .eq(PayRefundTrade::getRefundStatus, REFUND_SUCCESS)
                .ne(PayRefundTrade::getId, refund.getId()));
        final BigDecimal refundedAmount = successfulRefunds.stream()
                .map(PayRefundTrade::getRefundAmount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (refundedAmount.add(refund.getRefundAmount()).compareTo(payTrade.getPayAmount()) > 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "累计退款金额不能超过实付金额");
        }
        if (!REFUND_WAIT.equals(refund.getRefundStatus()) && !REFUND_PROCESSING.equals(refund.getRefundStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前退款状态不能执行");
        }
        final LocalDateTime now = LocalDateTime.now();
        final Long nextStatus;
        final String channelRefundNo;
        final String failReason;
        final RefundExecuteVO safeRequest = request == null ? new RefundExecuteVO() : request;
        if (Boolean.FALSE.equals(safeRequest.getSuccess())) {
            nextStatus = REFUND_FAILED;
            channelRefundNo = null;
            failReason = StringUtils.hasText(safeRequest.getFailReason())
                    ? safeRequest.getFailReason() : "渠道退款失败";
        } else if (!StringUtils.hasText(safeRequest.getChannelRefundNo())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "渠道退款流水号不能为空");
        } else {
            nextStatus = REFUND_SUCCESS;
            channelRefundNo = safeRequest.getChannelRefundNo();
            failReason = null;
        }
        if (refundTradeMapper.updateStatusIfActive(refund.getId(), nextStatus, channelRefundNo, failReason, now) != 1) {
            final PayRefundTrade finalRefund = refundTradeMapper.selectById(refundId);
            if (finalRefund == null) {
                throw new BusinessException(CommonErrorCode.NOT_FOUND, "退款单不存在");
            }
            return paymentConvert.toRefundTradeDTO(finalRefund);
        }
        refund.setRefundStatus(nextStatus);
        refund.setChannelRefundNo(channelRefundNo);
        refund.setFailReason(failReason);
        refund.setRefundTime(REFUND_SUCCESS.equals(nextStatus) ? now : null);
        refund.setUpdateTime(now);
        if (REFUND_FAILED.equals(nextStatus)) {
            return paymentConvert.toRefundTradeDTO(refund);
        }
        if (REFUND_PROCESSING.equals(nextStatus)) {
            return paymentConvert.toRefundTradeDTO(refund);
        }
        insertRefundFlow(refund, now);
        enqueueRefundSuccess(refund, now);
        return paymentConvert.toRefundTradeDTO(refund);
    }

    @Override
    public RefundTradeDTO createRefund(final RefundCreateVO request) {
        if (request == null || request.getOrderId() == null || request.getAfterSaleId() == null
                || request.getOrderItemId() == null
                || request.getRefundQty() == null || request.getRefundQty() <= 0 || request.getRefundAmount() == null
                || request.getRefundAmount().compareTo(BigDecimal.ZERO) <= 0
                || !StringUtils.hasText(request.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款参数不完整");
        }
        final PayRefundTrade existing = refundTradeMapper.selectOne(new LambdaQueryWrapper<PayRefundTrade>()
                .eq(PayRefundTrade::getIdempotentKey, request.getIdempotentKey()));
        if (existing != null) {
            requireSameRefundFingerprint(existing, request);
            return paymentConvert.toRefundTradeDTO(existing);
        }
        final PayTrade payTrade = payTradeMapper.selectByOrderIdForUpdate(request.getOrderId());
        if (payTrade == null || !TRADE_SUCCESS.equals(payTrade.getTradeStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "原支付单尚未支付成功");
        }
        final PayRefundTrade lockedExisting = refundTradeMapper.selectByIdempotentKeyForUpdate(request.getIdempotentKey());
        if (lockedExisting != null) {
            requireSameRefundFingerprint(lockedExisting, request);
            return paymentConvert.toRefundTradeDTO(lockedExisting);
        }
        final PayRefundTrade businessExisting = refundTradeMapper.selectByAfterSaleIdAndOrderItemIdForUpdate(
                request.getAfterSaleId(), request.getOrderItemId());
        if (businessExisting != null) {
            requireSameRefundFingerprint(businessExisting, request);
            return paymentConvert.toRefundTradeDTO(businessExisting);
        }
        final List<PayRefundTrade> refunds = refundTradeMapper.selectList(new LambdaQueryWrapper<PayRefundTrade>()
                .eq(PayRefundTrade::getPayNo, payTrade.getPayNo())
                .in(PayRefundTrade::getRefundStatus, List.of(REFUND_WAIT, REFUND_PROCESSING, REFUND_SUCCESS)));
        final BigDecimal reserved = refunds.stream().map(PayRefundTrade::getRefundAmount)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (reserved.add(request.getRefundAmount()).compareTo(payTrade.getPayAmount()) > 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "累计退款金额不能超过实付金额");
        }
        final PayRefundTrade refund = new PayRefundTrade();
        final Long id = IdWorker.getId();
        refund.setId(id);
        refund.setRefundNo("RF" + IdWorker.getIdStr());
        refund.setPayNo(payTrade.getPayNo());
        refund.setOrderId(request.getOrderId());
        refund.setAfterSaleId(request.getAfterSaleId());
        refund.setOrderItemId(request.getOrderItemId());
        refund.setRefundQty(request.getRefundQty());
        refund.setRefundAmount(request.getRefundAmount());
        refund.setRefundStatus(REFUND_WAIT);
        refund.setIdempotentKey(request.getIdempotentKey());
        refund.setCreateTime(LocalDateTime.now());
        refund.setUpdateTime(refund.getCreateTime());
        refund.setDeleted(0L);
        try {
            refundTradeMapper.insert(refund);
        } catch (DuplicateKeyException ex) {
            final PayRefundTrade concurrentRefund = refundTradeMapper.selectByAfterSaleIdAndOrderItemIdForUpdate(
                    request.getAfterSaleId(), request.getOrderItemId());
            if (concurrentRefund != null) {
                requireSameRefundFingerprint(concurrentRefund, request);
                return paymentConvert.toRefundTradeDTO(concurrentRefund);
            }
            final PayRefundTrade concurrentSameRequest = refundTradeMapper
                    .selectByIdempotentKeyForUpdate(request.getIdempotentKey());
            if (concurrentSameRequest != null) {
                requireSameRefundFingerprint(concurrentSameRequest, request);
                return paymentConvert.toRefundTradeDTO(concurrentSameRequest);
            }
            throw ex;
        }
        enqueueRefundRequested(refund, refund.getCreateTime());
        return paymentConvert.toRefundTradeDTO(refund);
    }

    private void requireSameRefundFingerprint(final PayRefundTrade refund, final RefundCreateVO request) {
        if (!Objects.equals(refund.getOrderId(), request.getOrderId())
                || !Objects.equals(refund.getAfterSaleId(), request.getAfterSaleId())
                || !Objects.equals(refund.getOrderItemId(), request.getOrderItemId())
                || !Objects.equals(refund.getRefundQty(), request.getRefundQty())
                || refund.getRefundAmount() == null
                || refund.getRefundAmount().compareTo(request.getRefundAmount()) != 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款幂等键或业务键已绑定其他请求");
        }
    }

    @Override
    public RefundTradeDTO retryRefund(final Long afterSaleId, final String idempotentKey) {
        if (afterSaleId == null || !StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后ID和幂等键不能为空");
        }
        final PayRefundTrade initialRefund = refundTradeMapper.selectOne(new LambdaQueryWrapper<PayRefundTrade>()
                .eq(PayRefundTrade::getAfterSaleId, afterSaleId)
                .eq(PayRefundTrade::getRefundStatus, REFUND_FAILED)
                .orderByDesc(PayRefundTrade::getId)
                .last("LIMIT 1"));
        if (initialRefund == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "没有可重试的失败退款单");
        }
        final PayTrade payTrade = payTradeMapper.selectByPayNoForUpdate(initialRefund.getPayNo());
        if (payTrade == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "原支付单不存在，退款重试不可执行");
        }
        final PayRefundTrade refund = refundTradeMapper.selectById(initialRefund.getId());
        if (refund == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "退款单不存在");
        }
        if (!REFUND_FAILED.equals(refund.getRefundStatus())) {
            return paymentConvert.toRefundTradeDTO(refund);
        }
        final PayRefundTrade sameRequest = refundTradeMapper.selectOne(new LambdaQueryWrapper<PayRefundTrade>()
                .eq(PayRefundTrade::getIdempotentKey, idempotentKey));
        if (sameRequest != null) {
            return paymentConvert.toRefundTradeDTO(sameRequest);
        }
        final LocalDateTime now = LocalDateTime.now();
        if (refundTradeMapper.updateFailedStatusToWait(refund.getId(), idempotentKey, now) != 1) {
            final PayRefundTrade finalRefund = refundTradeMapper.selectById(initialRefund.getId());
            if (finalRefund == null) {
                throw new BusinessException(CommonErrorCode.NOT_FOUND, "退款单不存在");
            }
            return paymentConvert.toRefundTradeDTO(finalRefund);
        }
        refund.setIdempotentKey(idempotentKey);
        refund.setRefundStatus(REFUND_WAIT);
        refund.setFailReason(null);
        refund.setChannelRefundNo(null);
        refund.setRefundTime(null);
        refund.setUpdateTime(now);
        enqueueRefundRequested(refund, now);
        return paymentConvert.toRefundTradeDTO(refund);
    }

    private void validateRefundSubmission(final PayRefundTrade refund, final PayTrade payTrade) {
        if (payTrade == null || payTrade.getPayAmount() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "原支付单不存在或金额异常");
        }
        if (!TRADE_SUCCESS.equals(payTrade.getTradeStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "原支付单尚未支付成功");
        }
        if (refund.getRefundAmount() == null || refund.getRefundAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款金额必须大于0");
        }
        if (refund.getOrderItemId() == null || refund.getRefundQty() == null || refund.getRefundQty() <= 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款订单商品和数量不能为空");
        }
        final List<PayRefundTrade> successfulRefunds = refundTradeMapper.selectList(
                new LambdaQueryWrapper<PayRefundTrade>()
                        .eq(PayRefundTrade::getPayNo, refund.getPayNo())
                        .eq(PayRefundTrade::getRefundStatus, REFUND_SUCCESS)
                        .ne(PayRefundTrade::getId, refund.getId()));
        final BigDecimal refundedAmount = successfulRefunds.stream()
                .map(PayRefundTrade::getRefundAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (refundedAmount.add(refund.getRefundAmount()).compareTo(payTrade.getPayAmount()) > 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "累计退款金额不能超过实付金额");
        }
    }

    private void validateCallback(final PaymentCallbackVO request) {
        if (request == null || !StringUtils.hasText(request.getPayNo())
                || request.getTradeStatus() == null || !StringUtils.hasText(request.getChannelTradeNo())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "支付回调参数不完整");
        }
    }

    private void insertPayFlow(final PayTrade trade, final LocalDateTime now) {
        final PayFundFlow exists = fundFlowMapper.selectOne(new LambdaQueryWrapper<PayFundFlow>()
                .eq(PayFundFlow::getBizNo, trade.getPayNo()).eq(PayFundFlow::getFlowType, 1L));
        if (exists != null) {
            return;
        }
        final PayFundFlow flow = new PayFundFlow();
        flow.setId(IdWorker.getId());
        flow.setFlowNo("FUND" + IdWorker.getIdStr());
        flow.setFlowType(1L);
        flow.setBizNo(trade.getPayNo());
        flow.setAmount(trade.getPayAmount());
        flow.setDirection(1L);
        flow.setSubjectType(4L);
        flow.setStatus(30L);
        flow.setChannelFlowNo(trade.getChannelTradeNo());
        flow.setCreateTime(now);
        flow.setUpdateTime(now);
        try {
            fundFlowMapper.insert(flow);
        } catch (DuplicateKeyException ignored) {
            // 资金流水唯一键已由并发请求写入，当前请求无需重复落库。
        }
    }

    private void insertRefundFlow(final PayRefundTrade refund, final LocalDateTime now) {
        final PayFundFlow exists = fundFlowMapper.selectOne(new LambdaQueryWrapper<PayFundFlow>()
                .eq(PayFundFlow::getBizNo, refund.getRefundNo()).eq(PayFundFlow::getFlowType, 2L));
        if (exists != null) {
            return;
        }
        final PayFundFlow flow = new PayFundFlow();
        flow.setId(IdWorker.getId());
        flow.setFlowNo("FUND" + IdWorker.getIdStr());
        flow.setFlowType(2L);
        flow.setBizNo(refund.getRefundNo());
        flow.setAmount(refund.getRefundAmount());
        flow.setDirection(2L);
        flow.setSubjectType(4L);
        flow.setStatus(30L);
        flow.setChannelFlowNo(refund.getChannelRefundNo());
        flow.setCreateTime(now);
        flow.setUpdateTime(now);
        try {
            fundFlowMapper.insert(flow);
        } catch (DuplicateKeyException ignored) {
            // `(biz_no, flow_type)` 唯一键保证并发重复执行不会新增第二笔退款流水。
        }
    }

    private void enqueuePaymentSuccess(final PayTrade trade, final PaymentCallbackVO request,
            final LocalDateTime occurredAt) {
        final EventEnvelope event = new EventEnvelope(
                "PAY-" + trade.getPayNo() + "-SUCCESS",
                request.getChannelTradeNo(),
                trade.getPayNo(),
                "PAYMENT_SUCCESS",
                1,
                occurredAt,
                Map.of("payNo", trade.getPayNo(), "orderNo", trade.getOrderNo(), "amount", trade.getPayAmount()));
        outboxPublisher.enqueue(event);
    }

    private void enqueueInventoryReleaseRequested(final PayTrade trade, final String idempotentKey,
            final LocalDateTime occurredAt) {
        final List<Map<String, Object>> items = payTradeMapper.selectInventoryItemsByOrderId(trade.getOrderId());
        if (items == null || items.isEmpty()) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单缺少库存明细");
        }
        final Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderNo", trade.getOrderNo());
        payload.put("payNo", trade.getPayNo());
        payload.put("idempotentKey", idempotentKey);
        payload.put("items", items);
        outboxPublisher.enqueue(new EventEnvelope(
                "INV-RELEASE-" + trade.getOrderNo() + "-" + idempotentKey,
                null,
                trade.getOrderNo(),
                "INVENTORY_RELEASE_REQUESTED",
                1,
                occurredAt, payload));
    }

    private void enqueueRefundSuccess(final PayRefundTrade refund, final LocalDateTime occurredAt) {
        final Map<String, Object> payload = new HashMap<>();
        payload.put("refundNo", refund.getRefundNo());
        payload.put("afterSaleId", refund.getAfterSaleId());
        payload.put("orderId", refund.getOrderId());
        payload.put("orderItemId", refund.getOrderItemId());
        payload.put("refundQty", refund.getRefundQty());
        payload.put("refundAmount", refund.getRefundAmount());
        final EventEnvelope event = new EventEnvelope(
                "REFUND-" + refund.getRefundNo() + "-SUCCESS", refund.getChannelRefundNo(), refund.getRefundNo(),
                "REFUND_SUCCESS", 1, occurredAt, payload);
        outboxPublisher.enqueue(event);
    }

    private void enqueueRefundRequested(final PayRefundTrade refund, final LocalDateTime occurredAt) {
        outboxPublisher.enqueue(new EventEnvelope(
                "REFUND-" + refund.getRefundNo() + "-REQUESTED", null, refund.getRefundNo(),
                "REFUND_REQUESTED", 1, occurredAt,
                Map.of("refundId", refund.getId(), "refundNo", refund.getRefundNo(),
                        "payNo", refund.getPayNo(), "afterSaleId", refund.getAfterSaleId(),
                        "orderId", refund.getOrderId(), "orderItemId", refund.getOrderItemId(),
                        "refundQty", refund.getRefundQty(), "refundAmount", refund.getRefundAmount(),
                        "idempotentKey", refund.getIdempotentKey())));
    }
}
