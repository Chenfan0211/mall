package com.mall.trade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.api.trade.dto.OrderDTO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.trade.convert.TradeConvert;
import com.mall.trade.entity.OrdOrder;
import com.mall.trade.entity.OrdOrderStatusLog;
import com.mall.trade.mapper.OrdOrderMapper;
import com.mall.trade.mapper.OrdOrderStatusLogMapper;
import com.mall.trade.service.OrderCommandService;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class OrderCommandServiceImpl implements OrderCommandService {
    private static final long WAIT_PAY = 10L;
    private static final long PAID = 20L;
    private static final long UNPAID = 10L;
    private static final long PAY_STATUS = 30L;
    private final OrdOrderMapper orderMapper;
    private final OrdOrderStatusLogMapper statusLogMapper;
    private final TradeConvert tradeConvert;

    public OrderCommandServiceImpl(final OrdOrderMapper orderMapper,
            final OrdOrderStatusLogMapper statusLogMapper, final TradeConvert tradeConvert) {
        this.orderMapper = orderMapper;
        this.statusLogMapper = statusLogMapper;
        this.tradeConvert = tradeConvert;
    }

    @Override
    @Transactional
    public OrderDTO markPaid(final String orderNo, final String payNo, final String idempotentKey) {
        if (!StringUtils.hasText(orderNo) || !StringUtils.hasText(payNo) || !StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单号、支付单号和幂等键不能为空");
        }
        final OrdOrder order = orderMapper.selectOne(new LambdaQueryWrapper<OrdOrder>()
                .eq(OrdOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "订单不存在");
        }
        if (Objects.equals(PAID, order.getTradeStatus()) && Objects.equals(PAY_STATUS, order.getPayStatus())) {
            return tradeConvert.toOrderDTO(order);
        }
        if (!Objects.equals(WAIT_PAY, order.getTradeStatus()) || !Objects.equals(UNPAID, order.getPayStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前订单状态不能标记支付成功");
        }
        final LocalDateTime now = LocalDateTime.now();
        final int updated = orderMapper.markPaidIfWaiting(order.getId(), now);
        if (updated != 1) {
            final OrdOrder current = orderMapper.selectById(order.getId());
            if (current != null && Objects.equals(PAID, current.getTradeStatus())
                    && Objects.equals(PAY_STATUS, current.getPayStatus())) {
                return tradeConvert.toOrderDTO(current);
            }
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单状态已被其他请求更新");
        }
        final OrdOrderStatusLog log = new OrdOrderStatusLog();
        log.setId(com.baomidou.mybatisplus.core.toolkit.IdWorker.getId());
        log.setOrderId(order.getId());
        log.setOrderItemId(null);
        log.setStatusLine(1L);
        log.setBeforeStatus(WAIT_PAY);
        log.setAfterStatus(PAID);
        log.setChangeReason("支付成功: " + payNo);
        log.setOperatorType(4L);
        log.setOperatorId(null);
        log.setCreateTime(now);
        log.setUpdateTime(now);
        statusLogMapper.insert(log);
        order.setTradeStatus(PAID);
        order.setPayStatus(PAY_STATUS);
        order.setPayTime(now);
        return tradeConvert.toOrderDTO(order);
    }
}
