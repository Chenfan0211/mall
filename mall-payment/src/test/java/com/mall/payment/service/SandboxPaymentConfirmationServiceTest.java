package com.mall.payment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.api.payment.dto.PaymentTradeDTO;
import com.mall.api.payment.vo.PaymentCallbackVO;
import com.mall.api.payment.vo.SandboxPaymentConfirmVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.security.MallLoginUser;
import com.mall.payment.convert.PaymentConvert;
import com.mall.payment.entity.PayTrade;
import com.mall.payment.mapper.PayTradeMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class SandboxPaymentConfirmationServiceTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void pendingTradeUsesDatabaseAmountAndVerifiedCallbackStateMachine() {
        authenticate(7L);
        final PayTradeMapper mapper = mock(PayTradeMapper.class);
        final PaymentCommandService commands = mock(PaymentCommandService.class);
        final PaymentConvert convert = mock(PaymentConvert.class);
        final PayTrade trade = trade(10L);
        final PaymentTradeDTO expected = new PaymentTradeDTO();
        expected.setPayNo("PAY-100");
        when(mapper.selectByOrderAndPayNoAndUserIdForUpdate(100L, "PAY-100", 7L)).thenReturn(trade);
        when(mapper.claimSandboxConfirmation(1L, "confirm-1")).thenReturn(1);
        when(commands.handleVerifiedCallback(org.mockito.ArgumentMatchers.any())).thenReturn(expected);
        final SandboxPaymentConfirmationService service =
                new SandboxPaymentConfirmationService(mapper, commands, convert);

        final PaymentTradeDTO actual = service.confirm(100L, "PAY-100", request("confirm-1"));

        assertSame(expected, actual);
        assertEquals("SANDBOX", actual.getEnvironmentMode());
        final ArgumentCaptor<PaymentCallbackVO> callback = ArgumentCaptor.forClass(PaymentCallbackVO.class);
        verify(commands).handleVerifiedCallback(callback.capture());
        verify(mapper).claimSandboxConfirmation(1L, "confirm-1");
        assertEquals("PAY-100", callback.getValue().getPayNo());
        assertEquals("SBX-PAY-100", callback.getValue().getChannelTradeNo());
        assertEquals(30L, callback.getValue().getTradeStatus());
        assertEquals(new BigDecimal("12.34"), callback.getValue().getPayAmount());
    }

    @Test
    void repeatedConfirmationReturnsStoredTerminalStateWithoutAnotherCallback() {
        authenticate(7L);
        final PayTradeMapper mapper = mock(PayTradeMapper.class);
        final PaymentCommandService commands = mock(PaymentCommandService.class);
        final PaymentConvert convert = mock(PaymentConvert.class);
        final PayTrade succeeded = trade(30L);
        succeeded.setChannelTradeNo("SBX-PAY-100");
        succeeded.setSandboxConfirmKey("confirm-1");
        final PaymentTradeDTO stored = new PaymentTradeDTO();
        stored.setPayNo("PAY-100");
        stored.setTradeStatus(30L);
        when(mapper.selectByOrderAndPayNoAndUserIdForUpdate(100L, "PAY-100", 7L)).thenReturn(succeeded);
        when(convert.toPaymentTradeDTO(succeeded)).thenReturn(stored);
        final SandboxPaymentConfirmationService service =
                new SandboxPaymentConfirmationService(mapper, commands, convert);

        assertSame(stored, service.confirm(100L, "PAY-100", request("confirm-1")));
        assertEquals("SANDBOX", stored.getEnvironmentMode());

        verify(commands, never()).handleVerifiedCallback(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void terminalTradeRejectsAnotherIdempotentKey() {
        authenticate(7L);
        final PayTradeMapper mapper = mock(PayTradeMapper.class);
        final PaymentCommandService commands = mock(PaymentCommandService.class);
        final PayTrade succeeded = trade(30L);
        succeeded.setSandboxConfirmKey("confirm-1");
        when(mapper.selectByOrderAndPayNoAndUserIdForUpdate(100L, "PAY-100", 7L)).thenReturn(succeeded);
        final SandboxPaymentConfirmationService service = new SandboxPaymentConfirmationService(
                mapper, commands, mock(PaymentConvert.class));

        assertThrows(BusinessException.class,
                () -> service.confirm(100L, "PAY-100", request("confirm-2")));

        verify(commands, never()).handleVerifiedCallback(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void confirmationRejectsTradeNotOwnedByCurrentTokenUser() {
        authenticate(7L);
        final PayTradeMapper mapper = mock(PayTradeMapper.class);
        final PaymentCommandService commands = mock(PaymentCommandService.class);
        final SandboxPaymentConfirmationService service = new SandboxPaymentConfirmationService(
                mapper, commands, mock(PaymentConvert.class));

        assertThrows(BusinessException.class,
                () -> service.confirm(100L, "PAY-100", request("confirm-1")));

        verify(commands, never()).handleVerifiedCallback(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void confirmationRejectsFailedTradeAndNonSandboxChannel() {
        authenticate(7L);
        final PayTradeMapper mapper = mock(PayTradeMapper.class);
        final PaymentCommandService commands = mock(PaymentCommandService.class);
        final SandboxPaymentConfirmationService service = new SandboxPaymentConfirmationService(
                mapper, commands, mock(PaymentConvert.class));
        final PayTrade failed = trade(40L);
        when(mapper.selectByOrderAndPayNoAndUserIdForUpdate(100L, "PAY-100", 7L)).thenReturn(failed);
        assertThrows(BusinessException.class,
                () -> service.confirm(100L, "PAY-100", request("confirm-1")));

        final PayTrade productionTrade = trade(10L);
        productionTrade.setChannelType(1L);
        when(mapper.selectByOrderAndPayNoAndUserIdForUpdate(100L, "PAY-100", 7L))
                .thenReturn(productionTrade);
        assertThrows(BusinessException.class,
                () -> service.confirm(100L, "PAY-100", request("confirm-2")));
        verify(commands, never()).handleVerifiedCallback(org.mockito.ArgumentMatchers.any());
    }

    private SandboxPaymentConfirmVO request(final String key) {
        final SandboxPaymentConfirmVO request = new SandboxPaymentConfirmVO();
        request.setIdempotentKey(key);
        return request;
    }

    private PayTrade trade(final Long status) {
        final PayTrade trade = new PayTrade();
        trade.setId(1L);
        trade.setOrderId(100L);
        trade.setOrderNo("ORD-100");
        trade.setPayNo("PAY-100");
        trade.setChannelType(99L);
        trade.setPayAmount(new BigDecimal("12.34"));
        trade.setTradeStatus(status);
        return trade;
    }

    private void authenticate(final Long userId) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new MallLoginUser(userId, "buyer", "user"), null, java.util.List.of()));
    }
}
