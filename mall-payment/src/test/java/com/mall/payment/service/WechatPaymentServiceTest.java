package com.mall.payment.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import com.mall.api.payment.vo.WechatPrepayRequestVO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.dto.WechatPrepayDTO;
import com.mall.payment.entity.PayTrade;
import com.mall.payment.mapper.PayTradeMapper;
import com.mall.common.security.MallLoginUser;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.jdbc.core.JdbcTemplate;
import com.mall.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

class WechatPaymentServiceTest {

    @Test
    void prepayRequestExposesOnlyIdempotentKeyToClients() throws Exception {
        final java.util.Set<String> properties = java.util.Arrays.stream(
                        java.beans.Introspector.getBeanInfo(WechatPrepayRequestVO.class).getPropertyDescriptors())
                .map(java.beans.PropertyDescriptor::getName)
                .filter(name -> !"class".equals(name))
                .collect(java.util.stream.Collectors.toSet());

        assertEquals(java.util.Set.of("idempotentKey"), properties);
    }

    @org.junit.jupiter.api.AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void prepay_withoutPayNo_rejectsRequest() {
        final WechatPaymentService service = new WechatPaymentService(
                new DisabledWechatPaymentGateway(), mock(PaymentCommandService.class),
                mock(PaymentTradeService.class), mock(JdbcTemplate.class), mock(PayTradeMapper.class));
        final WechatPrepayRequestVO request = new WechatPrepayRequestVO();
        request.setIdempotentKey("idem-1");

        assertThrows(BusinessException.class, () -> service.prepay(request));
    }

    @Test
    void prepay_disabledChannel_isExplicitlyRejected() {
        final WechatPaymentService service = new WechatPaymentService(
                new DisabledWechatPaymentGateway(), mock(PaymentCommandService.class),
                mock(PaymentTradeService.class), mock(JdbcTemplate.class), mock(PayTradeMapper.class));
        final WechatPrepayRequestVO request = new WechatPrepayRequestVO();
        request.setIdempotentKey("idem-1");

        assertThrows(BusinessException.class, () -> service.prepay(request));
    }

    @Test
    void prepayForOrder_reusesPersistedPrepayResponseUntilExpiry() {
        final WechatPaymentGateway gateway = mock(WechatPaymentGateway.class);
        final PaymentCommandService commandService = mock(PaymentCommandService.class);
        final PaymentTradeService tradeService = mock(PaymentTradeService.class);
        final JdbcTemplate jdbc = mock(JdbcTemplate.class);
        final PayTradeMapper mapper = mock(PayTradeMapper.class);
        final PayTrade trade = new PayTrade();
        trade.setPayNo("PAY-1");
        trade.setOrderId(100L);
        trade.setPayAmount(new java.math.BigDecimal("1.00"));
        trade.setTradeStatus(10L);
        when(mapper.lockOrderForPayment(100L)).thenReturn(20L);
        when(mapper.selectByOrderIdForUpdate(100L)).thenReturn(trade);
        when(mapper.selectByPayNoAndUserId("PAY-1", 7L)).thenReturn(trade);
        when(jdbc.queryForObject(anyString(), eq(String.class), eq("wx-app"), eq(7L))).thenReturn("openid");
        final WechatPrepayDTO dto = new WechatPrepayDTO();
        dto.setPayNo("PAY-1"); dto.setAppId("wx-app"); dto.setTimeStamp("1"); dto.setNonceStr("n");
        dto.setPackageValue("prepay_id=p"); dto.setSignType("RSA"); dto.setPaySign("sig");
        when(gateway.createPrepay(eq("PAY-1"), eq("openid"), any())).thenReturn(dto);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new MallLoginUser(7L, "user", "user"), null, java.util.List.of()));

        final WechatPaymentService service = new WechatPaymentService(gateway, commandService, tradeService,
                jdbc, mapper);
        service.setWechatAppId("wx-app");
        final WechatPrepayRequestVO request = new WechatPrepayRequestVO();
        request.setIdempotentKey("idem-1");

        assertEquals("prepay_id=p", service.prepayForOrder(100L, request).getPackageValue());
        assertEquals("prepay_id=p", service.prepayForOrder(100L, request).getPackageValue());
        verify(gateway, times(1)).createPrepay(eq("PAY-1"), eq("openid"), any());
        verify(mapper, times(1)).updateById(trade);
    }

    @Test
    void prepayForOrder_rejectsUnlockedOrderEvenWhenPaymentTradeAlreadyExists() {
        final WechatPaymentGateway gateway = mock(WechatPaymentGateway.class);
        final PayTradeMapper mapper = mock(PayTradeMapper.class);
        when(mapper.lockOrderForPayment(100L)).thenReturn(10L);
        final PayTrade existing = new PayTrade();
        existing.setOrderId(100L);
        existing.setPayNo("PAY-1");
        existing.setTradeStatus(10L);
        when(mapper.selectByOrderIdForUpdate(100L)).thenReturn(existing);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new MallLoginUser(7L, "user", "user"), null, java.util.List.of()));
        final WechatPaymentService service = new WechatPaymentService(gateway,
                mock(PaymentCommandService.class), mock(PaymentTradeService.class),
                mock(JdbcTemplate.class), mapper);
        final WechatPrepayRequestVO request = new WechatPrepayRequestVO();
        request.setIdempotentKey("idem-1");

        assertThrows(BusinessException.class, () -> service.prepayForOrder(100L, request));

        verify(mapper, never()).selectByOrderIdForUpdate(100L);
        verifyNoInteractions(gateway);
    }

    @Test
    void prepayForOrder_createsSandboxTradeWithDatabaseAmountAndSandboxChannelType() {
        final PayTradeMapper mapper = mock(PayTradeMapper.class);
        final JdbcTemplate jdbc = mock(JdbcTemplate.class);
        final java.util.concurrent.atomic.AtomicReference<PayTrade> inserted =
                new java.util.concurrent.atomic.AtomicReference<>();
        when(mapper.lockOrderForPayment(100L)).thenReturn(20L);
        when(mapper.selectByOrderIdForUpdate(100L)).thenReturn(null);
        when(mapper.insert(any(PayTrade.class))).thenAnswer(invocation -> {
            inserted.set(invocation.getArgument(0));
            return 1;
        });
        when(mapper.selectByPayNoAndUserId(anyString(), eq(7L))).thenAnswer(invocation -> inserted.get());
        when(mapper.selectOne(any())).thenAnswer(invocation -> inserted.get());
        final java.util.Map<String, Object> order = new java.util.HashMap<>();
        order.put("order_no", "ORD-100");
        order.put("user_id", 7L);
        order.put("pay_amount", new java.math.BigDecimal("12.34"));
        order.put("trade_status", 10L);
        order.put("pay_status", 10L);
        when(jdbc.queryForMap(anyString(), eq(100L))).thenReturn(order);
        when(jdbc.queryForObject(anyString(), eq(String.class), eq("sandbox-mini-app"), eq(7L)))
                .thenReturn("sandbox:buyer-a");
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new MallLoginUser(7L, "user", "user"), null, java.util.List.of()));
        final WechatPaymentService service = new WechatPaymentService(
                new SandboxWechatPaymentGateway(mapper), mock(PaymentCommandService.class),
                mock(PaymentTradeService.class), jdbc, mapper);
        service.setWechatAppId("sandbox-mini-app");
        final WechatPrepayRequestVO request = new WechatPrepayRequestVO();
        request.setIdempotentKey("sandbox-create-1");

        final WechatPrepayDTO response = service.prepayForOrder(100L, request);

        assertEquals(99L, inserted.get().getChannelType());
        assertEquals(new java.math.BigDecimal("12.34"), inserted.get().getPayAmount());
        assertEquals("SANDBOX", response.getChannelMode());
        assertEquals(new java.math.BigDecimal("12.34"), response.getPayAmount());
    }

    @Test
    void reconcile_terminalResponseWithoutChannelTradeNo_isRejected() {
        final WechatPaymentGateway gateway = mock(WechatPaymentGateway.class);
        final PaymentCommandService commandService = mock(PaymentCommandService.class);
        final PaymentTradeService tradeService = mock(PaymentTradeService.class);
        final PaymentCallbackVO callback = new PaymentCallbackVO();
        callback.setPayNo("PAY-1");
        callback.setTradeStatus(30L);
        callback.setPayAmount(new java.math.BigDecimal("1.00"));
        when(gateway.query("PAY-1")).thenReturn(callback);
        final WechatPaymentService service = new WechatPaymentService(gateway, commandService, tradeService,
                mock(JdbcTemplate.class), mock(PayTradeMapper.class));

        assertThrows(BusinessException.class, () -> service.reconcile("PAY-1"));
        verifyNoInteractions(commandService);
    }
}
