package com.mall.report.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.report.entity.ReportExportTask;
import com.mall.report.entity.ReportSnapshot;
import com.mall.report.mapper.ReportExportTaskMapper;
import com.mall.report.mapper.ReportSnapshotMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReportReadServiceImplTest {
    @Mock private ReportSnapshotMapper snapshotMapper;
    @Mock private ReportExportTaskMapper exportMapper;
    @InjectMocks private ReportReadServiceImpl service;

    @Test
    void snapshots_success() {
        final ReportSnapshot row = new ReportSnapshot();
        row.setId(1L);
        row.setSnapshotNo("RPT-001");
        final Page<ReportSnapshot> page = Page.of(1, 20);
        page.setTotal(1);
        page.setRecords(List.of(row));
        when(snapshotMapper.selectPage(any(), any())).thenReturn(page);

        final var result = service.snapshots(1, 20, null, null, null, null, null, null, null, null);

        assertEquals(1L, result.getTotal());
        assertEquals("RPT-001", result.getList().get(0).snapshotNo());
    }

    @Test
    void exports_empty() {
        when(exportMapper.selectPage(any(), any())).thenReturn(Page.<ReportExportTask>of(1, 20));
        assertEquals(0, service.exports(1, 20, null, null, null).getList().size());
    }
}
