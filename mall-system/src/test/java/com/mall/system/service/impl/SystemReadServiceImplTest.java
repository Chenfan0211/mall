package com.mall.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.system.entity.SysConfig;
import com.mall.system.entity.SysOperationLog;
import com.mall.system.mapper.SysConfigMapper;
import com.mall.system.mapper.SysOperationLogMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SystemReadServiceImplTest {
    @Mock private SysConfigMapper configMapper;
    @Mock private SysOperationLogMapper operationLogMapper;
    @InjectMocks private SystemReadServiceImpl service;

    @Test
    void pageConfigs_success() {
        final SysConfig row = new SysConfig();
        row.setId(1L);
        row.setConfigCode("risk.refund_rate.warning");
        final Page<SysConfig> page = Page.of(1, 20);
        page.setTotal(1);
        page.setRecords(List.of(row));
        when(configMapper.selectPage(any(), any())).thenReturn(page);

        final var result = service.pageConfigs(1, 20, null, null, null, "risk.");

        assertEquals(1L, result.getTotal());
        assertEquals("risk.refund_rate.warning", result.getList().get(0).configCode());
    }

    @Test
    void pageOperationLogs_empty() {
        when(operationLogMapper.selectPage(any(), any())).thenReturn(Page.<SysOperationLog>of(1, 20));
        assertEquals(0, service.pageOperationLogs(1, 20, null, null, null, null, null).getList().size());
    }
}
