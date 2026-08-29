package com.mall.trade.service.impl;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.mall.api.trade.dto.OrderDTO;
import com.mall.common.exception.BusinessException;
import com.mall.trade.convert.TradeConvert;
import com.mall.trade.entity.OrdOrder;
import com.mall.trade.mapper.OrdOrderMapper;
import com.mall.trade.mapper.OrdOrderStatusLogMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderCommandServiceImplTest {
    @Mock private OrdOrderMapper orderMapper;
    @Mock private OrdOrderStatusLogMapper statusLogMapper;
    @Mock private TradeConvert tradeConvert;
    @InjectMocks private OrderCommandServiceImpl service;

    @Test
    void markPaid_rejectsClosedOrder() {
        final OrdOrder order = new OrdOrder();
        order.setId(1L);
        order.setOrderNo("ORD-1");
        order.setTradeStatus(30L);
        order.setPayStatus(10L);
        when(orderMapper.selectOne(any())).thenReturn(order);
        assertThrows(BusinessException.class, () -> service.markPaid("ORD-1", "PAY-1", "idem-1"));
    }

    @Test
    void markPaid_isIdempotentWhenAlreadyPaid() {
        final OrdOrder order = new OrdOrder();
        order.setId(1L);
        order.setOrderNo("ORD-1");
        order.setTradeStatus(20L);
        order.setPayStatus(30L);
        final OrderDTO dto = new OrderDTO();
        when(orderMapper.selectOne(any())).thenReturn(order);
        when(tradeConvert.toOrderDTO(order)).thenReturn(dto);
        service.markPaid("ORD-1", "PAY-1", "idem-1");
    }
}
