package com.mall.job.mapper;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class InventorySagaCompensationQueryContractTest {

    @Test
    void compensationQueryCoversFailedAndStuckInventorySagaStates() throws Exception {
        final String xml;
        try (var stream = getClass().getResourceAsStream("/mapper/MallJobBizMapper.xml")) {
            if (stream == null) throw new IllegalStateException("MallJobBizMapper.xml 不存在");
            xml = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertTrue(xml.contains("inventory_lock_status IN (50, 60, 70)"),
                "补偿扫描必须覆盖释放异常、售出确认请求中和释放请求中");
        assertTrue(xml.contains("inventory_lock_retry_count &lt; 3"),
                "补偿扫描必须限制最大重试次数");
    }
}
