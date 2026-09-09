package com.mall.notify.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.notify.entity.MsgRecord;
import com.mall.notify.mapper.MsgRecordMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MessageRecordServiceImplTest {
    @Mock private MsgRecordMapper mapper;
    @InjectMocks private MessageRecordServiceImpl service;

    @Test
    void page_success() {
        final MsgRecord row = new MsgRecord();
        row.setId(1L);
        row.setTitle("到货通知");
        final Page<MsgRecord> page = Page.of(1, 20);
        page.setTotal(1);
        page.setRecords(List.of(row));
        when(mapper.selectPage(any(), any())).thenReturn(page);

        final var result = service.page(1, 20, null, null, null, null, null);

        assertEquals(1L, result.getTotal());
        assertEquals("到货通知", result.getList().get(0).title());
    }

    @Test
    void page_empty() {
        when(mapper.selectPage(any(), any())).thenReturn(Page.of(1, 20));
        assertEquals(0, service.page(1, 20, null, null, null, null, null).getList().size());
    }
}
