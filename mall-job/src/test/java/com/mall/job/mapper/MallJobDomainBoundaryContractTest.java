package com.mall.job.mapper;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class MallJobDomainBoundaryContractTest {

    private static final Pattern CORE_DOMAIN_DML = Pattern.compile(
            "(?is)\\b(?:update|insert\\s+into|delete\\s+from)\\s+(?:ord_|pay_|fin_|wms_|pur_)[a-z0-9_]*");

    @Test
    void scheduledJobMapperNeverMutatesCoreDomainTables() throws Exception {
        final String xml;
        try (var stream = getClass().getResourceAsStream("/mapper/MallJobBizMapper.xml")) {
            if (stream == null) throw new IllegalStateException("MallJobBizMapper.xml 不存在");
            xml = new String(stream.readAllBytes(), StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
        }
        assertFalse(CORE_DOMAIN_DML.matcher(xml).find(),
                "mall-job 只能扫描业务键并调用领域命令，禁止跨域修改订单、支付、资金、采购或 WMS 表");
    }
}
