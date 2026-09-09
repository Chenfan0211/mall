package com.mall.api.contract;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class FinanceWithdrawCommandContractTest {

    @Test
    void financeApiMustExposeAWithdrawCommandForOtherDomains() throws Exception {
        final Path command = Path.of("src/main/java/com/mall/api/finance/command/FinanceWithdrawCommand.java");

        assertTrue(Files.exists(command), "Station 必须通过 Finance 领域命令申请或撤回提现");
    }
}
