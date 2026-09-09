package com.mall.job.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.job.entity.SysTask;
import com.mall.job.mapper.SysTaskMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class JobTaskQueryServiceImplTest {
    @Mock private SysTaskMapper mapper;
    @InjectMocks private JobTaskQueryServiceImpl service;

    @Test
    void pageTasks_success() {
        final SysTask row = new SysTask();
        row.setId(1L);
        row.setTaskCode("ORDER_CLOSE_DELAY");
        final Page<SysTask> page = Page.of(1, 20);
        page.setTotal(1);
        page.setRecords(List.of(row));
        when(mapper.selectPage(any(), any())).thenReturn(page);

        final var result = service.pageTasks(1, 20, null, null, null);

        assertEquals(1L, result.getTotal());
        assertEquals("ORDER_CLOSE_DELAY", result.getList().get(0).taskCode());
    }

    @Test
    void pageTasks_empty() {
        when(mapper.selectPage(any(), any())).thenReturn(Page.<SysTask>of(1, 20));
        assertEquals(0, service.pageTasks(1, 20, null, null, null).getList().size());
    }
}
