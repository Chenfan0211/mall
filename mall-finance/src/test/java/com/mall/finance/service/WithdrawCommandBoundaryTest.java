package com.mall.finance.service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class WithdrawCommandBoundaryTest {

    @Test
    void financeServiceMustOwnTheWithdrawApplyCommand() {
        assertTrue(Arrays.stream(WithdrawService.class.getMethods())
                .anyMatch(method -> method.getName().equals("applyWithdraw")),
                "提现申请命令必须由 Finance 服务承接");
    }
}
