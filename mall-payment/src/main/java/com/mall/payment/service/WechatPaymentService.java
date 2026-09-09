package com.mall.payment.service;

import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.dto.RefundTradeDTO;
import com.mall.api.payment.dto.WechatPrepayDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.vo.WechatNotifyVO;
import com.mall.api.payment.vo.WechatPrepayRequestVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.security.CurrentUser;
import com.mall.payment.mapper.PayTradeMapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.payment.entity.PayTrade;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class WechatPaymentService {
    private final WechatPaymentGateway gateway;
    private final PaymentCommandService commandService;
    private final PaymentTradeService tradeService;
    private final JdbcTemplate jdbcTemplate;
    private final PayTradeMapper payTradeMapper;
    private String wechatAppId = "";

    public WechatPaymentService(final WechatPaymentGateway gateway,
            final PaymentCommandService commandService, final PaymentTradeService tradeService,
            final JdbcTemplate jdbcTemplate,
            final PayTradeMapper payTradeMapper) {
        this.gateway = gateway;
        this.commandService = commandService;
        this.tradeService = tradeService;
        this.jdbcTemplate = jdbcTemplate;
        this.payTradeMapper = payTradeMapper;
    }

    @org.springframework.beans.factory.annotation.Value("${payment.wechat.app-id:}")
    public void setWechatAppId(final String wechatAppId) {
        this.wechatAppId = wechatAppId == null ? "" : wechatAppId.trim();
    }

    public WechatPrepayDTO prepay(final WechatPrepayRequestVO request) {
        if (request == null || !StringUtils.hasText(request.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "预支付参数不完整");
        }
        throw new BusinessException(CommonErrorCode.PARAM_ERROR, "预支付必须通过订单路径提交");
    }

    @Transactional
    public WechatPrepayDTO prepayForOrder(final Long orderId, final WechatPrepayRequestVO request) {
        if (orderId == null || request == null || !StringUtils.hasText(request.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "预支付参数不完整");
        }
        final Long userId = CurrentUser.requireId();
        final Long inventoryLockStatus = payTradeMapper.lockOrderForPayment(orderId);
        if (inventoryLockStatus == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "订单不存在");
        }
        if (!Long.valueOf(20L).equals(inventoryLockStatus)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单库存尚未锁定，不能发起支付");
        }
        PayTrade trade = payTradeMapper.selectByOrderIdForUpdate(orderId);
        if (trade == null) {
            trade = createTradeForOrder(orderId, userId, request.getIdempotentKey());
        }
        if (trade.getOrderId() == null || !orderId.equals(trade.getOrderId())) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "订单支付单不存在");
        }
        if (!java.util.Objects.equals(trade.getTradeStatus(), 10L)
                && !java.util.Objects.equals(trade.getTradeStatus(), 20L)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前支付单状态不可预支付");
        }
        if (payTradeMapper.selectByPayNoAndUserId(trade.getPayNo(), userId) == null) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "订单不属于当前用户");
        }
        final String openId;
        try {
            if (!StringUtils.hasText(wechatAppId)) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "微信小程序 AppID 未配置");
            }
            openId = jdbcTemplate.queryForObject(
                    "SELECT open_id FROM usr_wechat_identity WHERE app_id = ? AND user_id = ?"
                            + " AND is_deleted = 0 LIMIT 1",
                    String.class, wechatAppId, userId);
        } catch (org.springframework.dao.EmptyResultDataAccessException exception) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前用户未绑定微信小程序身份");
        }
        if (!StringUtils.hasText(openId)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前用户未绑定微信小程序身份");
        }
        if (hasUsablePrepay(trade)) {
            return cachedPrepay(trade);
        }
        final WechatPrepayDTO created = gateway.createPrepay(trade.getPayNo(), openId, request);
        if (created == null || !StringUtils.hasText(created.getPackageValue())
                || !StringUtils.hasText(created.getPaySign())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信预支付响应不完整");
        }
        trade.setPrepayId(created.getPrepayId());
        trade.setPrepayAppId(created.getAppId());
        trade.setPrepayTimeStamp(created.getTimeStamp());
        trade.setPrepayNonceStr(created.getNonceStr());
        trade.setPrepayPackage(created.getPackageValue());
        trade.setPrepaySignType(created.getSignType());
        trade.setPrepayPaySign(created.getPaySign());
        trade.setPrepayExpireTime(java.time.LocalDateTime.now().plusMinutes(4));
        trade.setUpdateTime(java.time.LocalDateTime.now());
        payTradeMapper.updateById(trade);
        return created;
    }

    private boolean hasUsablePrepay(final PayTrade trade) {
        return StringUtils.hasText(trade.getPrepayPackage())
                && StringUtils.hasText(trade.getPrepayPaySign())
                && trade.getPrepayExpireTime() != null
                && trade.getPrepayExpireTime().isAfter(java.time.LocalDateTime.now());
    }

    private WechatPrepayDTO cachedPrepay(final PayTrade trade) {
        final WechatPrepayDTO result = new WechatPrepayDTO();
        result.setPayNo(trade.getPayNo());
        result.setPrepayId(trade.getPrepayId());
        result.setAppId(trade.getPrepayAppId());
        result.setTimeStamp(trade.getPrepayTimeStamp());
        result.setNonceStr(trade.getPrepayNonceStr());
        result.setPackageValue(trade.getPrepayPackage());
        result.setSignType(trade.getPrepaySignType());
        result.setPaySign(trade.getPrepayPaySign());
        result.setPayAmount(trade.getPayAmount());
        if (WechatPaymentGateway.SANDBOX_WECHAT_CHANNEL_TYPE.equals(trade.getChannelType())) {
            result.setChannelMode(WechatPaymentGateway.SANDBOX_CHANNEL_MODE);
        }
        return result;
    }

    private PayTrade createTradeForOrder(final Long orderId, final Long userId, final String requestKey) {
        final java.util.Map<String, Object> order;
        try {
            order = jdbcTemplate.queryForMap(
                    "SELECT order_no, user_id, pay_amount, trade_status, pay_status, expire_time "
                            + "FROM ord_order WHERE id = ? AND is_deleted = 0 FOR UPDATE", orderId);
        } catch (org.springframework.dao.EmptyResultDataAccessException exception) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "订单不存在");
        }
        final Object owner = order.get("user_id");
        if (owner == null || !userId.equals(((Number) owner).longValue())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "订单不属于当前用户");
        }
        final Number tradeStatus = asNumber(order.get("trade_status"));
        final Number payStatus = asNumber(order.get("pay_status"));
        final java.math.BigDecimal payAmount = asDecimal(order.get("pay_amount"));
        if (tradeStatus == null || payStatus == null || payAmount == null || payAmount.signum() < 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单支付状态或金额异常");
        }
        if (tradeStatus.longValue() != 10L || payStatus.longValue() != 10L) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "只有未支付订单才能发起支付");
        }
        final Object expire = order.get("expire_time");
        final java.time.LocalDateTime expireTime = toLocalDateTime(expire);
        if (expireTime != null && expireTime.isBefore(java.time.LocalDateTime.now())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单已超过支付时间");
        }
        final String scopedKey = orderId + ":" + requestKey;
        final PayTrade trade = new PayTrade();
        trade.setId(IdWorker.getId());
        trade.setPayNo("PAY-" + java.util.UUID.randomUUID().toString().replace("-", ""));
        trade.setOrderId(orderId);
        trade.setOrderNo(String.valueOf(order.get("order_no")));
        final Long channelType = gateway.channelType();
        trade.setChannelType(channelType == null ? WechatPaymentGateway.WECHAT_CHANNEL_TYPE : channelType);
        trade.setPayAmount(payAmount);
        trade.setTradeStatus(10L);
        trade.setIdempotentKey(scopedKey);
        trade.setCreateTime(java.time.LocalDateTime.now());
        trade.setUpdateTime(trade.getCreateTime());
        try {
            payTradeMapper.insert(trade);
            return trade;
        } catch (org.springframework.dao.DuplicateKeyException duplicate) {
            final PayTrade existing = payTradeMapper.selectByOrderIdForUpdate(orderId);
            if (existing != null) return existing;
            throw duplicate;
        }
    }

    private Number asNumber(final Object value) {
        return value instanceof Number number ? number : null;
    }

    private java.math.BigDecimal asDecimal(final Object value) {
        if (value instanceof java.math.BigDecimal decimal) return decimal;
        if (value instanceof Number number) return new java.math.BigDecimal(number.toString());
        return null;
    }

    private java.time.LocalDateTime toLocalDateTime(final Object value) {
        if (value instanceof java.sql.Timestamp timestamp) return timestamp.toLocalDateTime();
        if (value instanceof java.time.LocalDateTime localDateTime) return localDateTime;
        if (value instanceof java.util.Date date) {
            return date.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDateTime();
        }
        return null;
    }

    public PaymentTradeDTO notify(final WechatNotifyVO request) {
        final PaymentCallbackVO callback = gateway.verifyNotification(request);
        if (callback == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信支付通知验签失败");
        }
        return commandService.handleVerifiedCallback(callback);
    }

    public RefundTradeDTO refundNotify(final WechatNotifyVO request) {
        if (request == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "微信退款通知不能为空");
        }
        final WechatPaymentGateway.RefundNotification callback = gateway.verifyRefundNotification(request);
        if (callback == null || !StringUtils.hasText(callback.refundNo())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信退款通知缺少退款单号");
        }
        return commandService.handleRefundCallback(callback.refundNo(), callback.channelRefundNo(),
                callback.success(), callback.failReason(), callback.outTradeNo(), callback.refundAmount(),
                callback.currency());
    }

    public PaymentTradeDTO query(final String payNo) {
        if (!StringUtils.hasText(payNo)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "支付单号不能为空");
        }
        return tradeService.getTradeByPayNo(payNo);
    }

    public PaymentTradeDTO queryForUser(final String payNo, final Long userId) {
        if (!StringUtils.hasText(payNo) || userId == null) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "支付单查询主体无效");
        }
        return tradeService.getTradeByPayNoForUser(payNo, userId);
    }

    public PaymentTradeDTO queryForUser(final Long orderId, final String payNo, final Long userId) {
        if (orderId == null || !StringUtils.hasText(payNo) || userId == null) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "支付查询主体无效");
        }
        final com.mall.payment.entity.PayTrade trade = payTradeMapper.selectByPayNoAndUserId(payNo, userId);
        if (trade == null || !orderId.equals(trade.getOrderId())) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "支付单不存在");
        }
        return queryForUser(payNo, userId);
    }

    /** Internal compensation command: channel query is read-only until a terminal result is returned. */
    @Transactional
    public PaymentTradeDTO reconcile(final String payNo) {
        if (!StringUtils.hasText(payNo)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "支付单号不能为空");
        }
        final PaymentCallbackVO callback = gateway.query(payNo);
        if (callback == null || !payNo.equals(callback.getPayNo())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信查单响应无效");
        }
        if (callback.getTradeStatus() == 30L || callback.getTradeStatus() == 40L
                || callback.getTradeStatus() == 50L) {
            if (callback.getTradeStatus() == 30L && !StringUtils.hasText(callback.getChannelTradeNo())) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "微信查单终态缺少渠道流水号，可重试");
            }
            return commandService.handleVerifiedCallback(callback);
        }
        return tradeService.getTradeByPayNo(payNo);
    }
}
