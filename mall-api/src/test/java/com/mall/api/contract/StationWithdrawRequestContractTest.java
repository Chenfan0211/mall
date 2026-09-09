package com.mall.api.contract;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mall.api.station.vo.StationWithdrawApplyVO;
import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.Test;

class StationWithdrawRequestContractTest {

    @Test
    void withdrawRequestMustNotAcceptClientControlledAccountAndMustRequireIdempotentKey() {
        final List<Field> fields = List.of(StationWithdrawApplyVO.class.getDeclaredFields());

        assertFalse(fields.stream().map(Field::getName).anyMatch("accountId"::equals));
        assertTrue(fields.stream().map(Field::getName).anyMatch("idempotentKey"::equals));
    }
}
