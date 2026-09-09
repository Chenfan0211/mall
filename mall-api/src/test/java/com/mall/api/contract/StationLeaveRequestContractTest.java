package com.mall.api.contract;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mall.api.station.vo.StationLeaveApplyVO;
import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.Test;

class StationLeaveRequestContractTest {

    @Test
    void leaveRequestMustDeriveStationAndLeaderFromAuthenticatedSubject() {
        final List<String> fields = List.of(StationLeaveApplyVO.class.getDeclaredFields()).stream()
                .map(Field::getName)
                .toList();

        assertFalse(fields.contains("stationId"));
        assertFalse(fields.contains("leaderId"));
        assertTrue(fields.contains("periodId"));
        assertTrue(fields.contains("idempotentKey"));
    }
}
