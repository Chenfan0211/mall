package com.mall.trade.controller;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import com.mall.trade.service.OrderCommandService;
import com.mall.trade.service.OrderDeliveryConfirmationService;
import com.mall.trade.service.OrderService;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class OrderControllerDependencyContractTest {

    @Test
    void coreOrderCommandDependenciesAreRequiredConstructorArguments() {
        final Class<?>[][] constructors = Arrays.stream(OrderController.class.getConstructors())
                .map(constructor -> constructor.getParameterTypes())
                .toArray(Class<?>[][]::new);

        assertArrayEquals(new Class<?>[][] {
                {OrderService.class, OrderCommandService.class, OrderDeliveryConfirmationService.class}
        }, constructors);
    }
}
