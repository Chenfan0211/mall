package com.mall.payment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.dto.RefundTradeDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.vo.RefundExecuteVO;
import com.mall.api.payment.event.PaymentSuccessEvent;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.context.ApplicationEventPublisher;

@Service
@Transactional
public class PaymentCommandServiceImpl implements PaymentCommandService {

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
    private ApplicationEventPublisher eventPublisher;

    public PaymentCommandServiceImpl(
            final PayTradeMapper payTradeMapper,
            final PayRefundTradeMapper refundTradeMapper,
            final PayFundFlowMapper fundFlowMapper,
            final PaymentConvert paymentConvert) {
        this.payTradeMapper = payTradeMapper;
        this.refundTradeMapper = refundTradeMapper;
        this.fundFlowMapper = fundFlowMapper;
        this.paymentConvert = paymentConvert;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setEventPublisher(final ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Override
    public PaymentTradeDTO handleCallback(final PaymentCallbackVO request) {
        validateCallback(request);
        final PayTrade trade = payTradeMapper.selectOne(new LambdaQueryWrapper<PayTrade>()
                .eq(PayTrade::getPayNo, request.getPayNo()));
        if (trade == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "支付单不存在");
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
        }
        return paymentConvert.toPaymentTradeDTO(trade);
    }

    @Override
    public PaymentTradeDTO cancel(final String payNo, final String idempotentKey) {
        if (!StringUtils.hasText(payNo) || !StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "支付单号和幂等键不能为空");
        }
        final PayTrade trade = payTradeMapper.selectOne(new LambdaQueryWrapper<PayTrade>()
                .eq(PayTrade::getPayNo, payNo));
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
        return paymentConvert.toPaymentTradeDTO(trade);
    }

    @Override
    public RefundTradeDTO executeRefund(final Long refundId, final RefundExecuteVO request) {
        if (refundId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款单ID不能为空");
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
        final PayTrade payTrade = payTradeMapper.selectOne(new LambdaQueryWrapper<PayTrade>()
                .eq(PayTrade::getPayNo, refund.getPayNo()));
        if (payTrade == null || payTrade.getPayAmount() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "原支付单不存在或金额异常");
        }
        if (!TRADE_SUCCESS.equals(payTrade.getTradeStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "原支付单尚未支付成功");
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
        if (!REFUND_WAIT.equals(refund.getRefundStatus()) && !REFUND_PROCESSING.equals(refund.getRefundStatus())
                && !REFUND_FAILED.equals(refund.getRefundStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前退款状态不能执行");
        }
        final RefundExecuteVO safeRequest = request == null ? new RefundExecuteVO() : request;
        final LocalDateTime now = LocalDateTime.now();
        refund.setUpdateTime(now);
        if (Boolean.FALSE.equals(safeRequest.getSuccess())) {
            refund.setRefundStatus(REFUND_FAILED);
            refund.setFailReason(StringUtils.hasText(safeRequest.getFailReason())
                    ? safeRequest.getFailReason() : "渠道退款失败");
            refundTradeMapper.updateById(refund);
            return paymentConvert.toRefundTradeDTO(refund);
        }
        if (!StringUtils.hasText(safeRequest.getChannelRefundNo())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "渠道退款流水号不能为空");
        }
        refund.setRefundStatus(REFUND_SUCCESS);
        refund.setChannelRefundNo(safeRequest.getChannelRefundNo());
        refund.setRefundTime(now);
        refundTradeMapper.updateById(refund);
        insertRefundFlow(refund, now);
        return paymentConvert.toRefundTradeDTO(refund);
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
        fundFlowMapper.insert(flow);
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
        fundFlowMapper.insert(flow);
    }
}
