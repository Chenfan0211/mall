package com.mall.product.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.product.entity.PrdRankTag;
import com.mall.product.mapper.PrdRankTagMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RankTagServiceImplTest {
    @Mock private PrdRankTagMapper mapper;
    @InjectMocks private RankTagServiceImpl service;

    @Test
    void pageRankTags_success() {
        final PrdRankTag row = new PrdRankTag();
        row.setId(1L);
        row.setTagName("热销榜");
        final Page<PrdRankTag> page = Page.of(1, 20);
        page.setTotal(1);
        page.setRecords(List.of(row));
        when(mapper.selectPage(any(), any())).thenReturn(page);

        final var result = service.pageRankTags(1, 20, null, null, null);

        assertEquals(1L, result.getTotal());
        assertEquals("热销榜", result.getList().get(0).tagName());
    }

    @Test
    void pageRankTags_empty() {
        when(mapper.selectPage(any(), any())).thenReturn(Page.<PrdRankTag>of(1, 20));
        assertEquals(0, service.pageRankTags(1, 20, null, null, null).getList().size());
    }
}
