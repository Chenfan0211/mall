package com.mall.trade.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.trade.entity.OrdOrder;
import com.mall.trade.mapper.OrdOrderMapper;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** 消费 WMS 结果事件后收敛订单库存 Saga 状态。 */
@Service
public class OrderInventorySagaService {
    private static final long SOLD = 30L;
    private static final long RELEASED = 40L;
    private static final long LOCKED = 20L;
    private static final long LOCK_FAILED = 80L;
    private final OrdOrderMapper orderMapper;
    private final OutboxPublisher outboxPublisher;

    public OrderInventorySagaService(final OrdOrderMapper orderMapper, final OutboxPublisher outboxPublisher) {
        this.orderMapper = orderMapper;
        this.outboxPublisher = outboxPublisher;
    }

    @Transactional
    public void markLocked(final String orderNo) {
        requireOrderNo(orderNo);
        final int affected = orderMapper.markInventoryLocked(orderNo);
        final OrdOrder current = current(orderNo);
        if (affected == 0) {
            requireExpected(current, LOCKED);
            return;
        }
        if (current == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "库存结果对应订单不存在");
        }
        final Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", current.getId());
        payload.put("orderNo", current.getOrderNo());
        payload.put("userId", current.getUserId());
        payload.put("payAmount", current.getPayAmount());
        outboxPublisher.enqueue(new EventEnvelope("ORDER_CREATED-" + current.getId(), null, orderNo,
                "ORDER_CREATED", 1, LocalDateTime.now(), payload));
    }

    @Transactional
    public void markLockFailed(final String orderNo, final String reason) {
        requireOrderNo(orderNo);
        if (!StringUtils.hasText(reason)) throw new IllegalArgumentException("库存失败结果缺少原因");
        final int affected = orderMapper.markInventoryLockFailed(orderNo,
                reason.length() <= 500 ? reason : reason.substring(0, 500));
        if (affected == 0) requireExpected(current(orderNo), LOCK_FAILED);
    }

    @Transactional
    public void markReleased(final String orderNo) {
        update(orderNo, RELEASED, orderMapper.markInventoryReleased(orderNo));
    }

    @Transactional
    public void markSold(final String orderNo) {
        update(orderNo, SOLD, orderMapper.markInventorySold(orderNo));
    }

    private void update(final String orderNo, final long expected, final int affected) {
        requireOrderNo(orderNo);
        if (affected == 1) return;
        requireExpected(current(orderNo), expected);
    }

    private OrdOrder current(final String orderNo) {
        return orderMapper.selectOne(new LambdaQueryWrapper<OrdOrder>().eq(OrdOrder::getOrderNo, orderNo));
    }

    private void requireExpected(final OrdOrder current, final long expected) {
        if (current != null && Long.valueOf(expected).equals(current.getInventoryLockStatus())) return;
        throw new BusinessException(current == null ? CommonErrorCode.NOT_FOUND : CommonErrorCode.CONFLICT,
                current == null ? "库存结果对应订单不存在" : "订单库存 Saga 状态不允许当前结果");
    }

    private void requireOrderNo(final String orderNo) {
        if (!StringUtils.hasText(orderNo)) throw new IllegalArgumentException("库存结果事件缺少订单号");
    }
}
