package com.mall.payment.config;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mall.payment.controller.PaymentTradeController;
import com.mall.payment.mapper.PayTradeMapper;
import com.mall.payment.service.PaymentCommandService;
import com.mall.payment.service.PaymentTradeService;
import com.mall.payment.service.WechatPaymentGateway;
import com.mall.payment.service.WechatPaymentService;
import java.lang.reflect.Constructor;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class CorePaymentDependencyContractTest {

    @Test
    void paymentCoreUsesOneConstructorWithRequiredDependencies() {
        final Constructor<?>[] serviceConstructors = WechatPaymentService.class.getConstructors();
        assertEquals(1, serviceConstructors.length);
        assertArrayEquals(new Class<?>[] {
                WechatPaymentGateway.class,
                PaymentCommandService.class,
                PaymentTradeService.class,
                JdbcTemplate.class,
                PayTradeMapper.class
        }, serviceConstructors[0].getParameterTypes());

        final Constructor<?>[] controllerConstructors = PaymentTradeController.class.getConstructors();
        assertEquals(1, controllerConstructors.length);
        assertArrayEquals(new Class<?>[] {
                PaymentTradeService.class,
                PaymentCommandService.class,
                WechatPaymentService.class
        }, controllerConstructors[0].getParameterTypes());
    }
}
