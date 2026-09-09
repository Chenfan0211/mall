package com.mall.content.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.exception.BusinessException;
import com.mall.content.entity.SaleActivity;
import com.mall.content.mapper.SaleActivityMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ActivityServiceImplTest {
    @Mock private SaleActivityMapper mapper;
    @InjectMocks private ActivityServiceImpl service;

    @Test
    void page_success() {
        final SaleActivity row = new SaleActivity();
        row.setId(1L);
        row.setActivityName("产地直采");
        final Page<SaleActivity> page = Page.of(1, 20);
        page.setTotal(1);
        page.setRecords(List.of(row));
        when(mapper.selectPage(any(), any())).thenReturn(page);

        final var result = service.page(1, 20, null, null, null, null, null);

        assertEquals(1L, result.getTotal());
        assertEquals("产地直采", result.getList().get(0).activityName());
    }

    @Test
    void get_notFound() {
        when(mapper.selectById(99L)).thenReturn(null);
        assertThrows(BusinessException.class, () -> service.get(99L));
    }
}
