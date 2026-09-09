package com.mall.station.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.station.dto.LeaderScoreDTO;
import com.mall.station.entity.UsrStationApply;
import com.mall.station.mapper.LeaderScoreMapper;
import com.mall.station.mapper.UsrStationApplyMapper;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StationManagementReadServiceImplTest {

    @Mock
    private UsrStationApplyMapper applyMapper;

    @Mock
    private LeaderScoreMapper leaderScoreMapper;

    @InjectMocks
    private StationManagementReadServiceImpl service;

    @Test
    void pageLeaderApplications_successAndMasksMobile() {
        final UsrStationApply row = new UsrStationApply();
        row.setId(1L);
        row.setApplyNo("APPLY-001");
        row.setContactMobile("13900139000");
        final Page<UsrStationApply> page = Page.of(1, 20);
        page.setTotal(1);
        page.setRecords(List.of(row));
        when(applyMapper.selectPage(any(), any())).thenReturn(page);

        final var result = service.pageLeaderApplications(1, 20, "APPLY", 100L, 200L, 10L);

        assertEquals(1L, result.getTotal());
        assertEquals("APPLY-001", result.getList().get(0).applyNo());
        assertEquals("139****9000", result.getList().get(0).contactMobile());
    }

    @Test
    void pageLeaderScores_success() {
        final LeaderScoreDTO row = new LeaderScoreDTO();
        row.setLeaderId(1L);
        row.setScore(new BigDecimal("4.8"));
        final Page<LeaderScoreDTO> page = Page.of(1, 20);
        page.setTotal(1);
        page.setRecords(List.of(row));
        when(leaderScoreMapper.selectLeaderScores(any(), eq("leader"), eq(100L), eq(200L))).thenReturn(page);

        final var result = service.pageLeaderScores(1, 20, "leader", 100L, 200L);

        assertEquals(1L, result.getTotal());
        assertEquals(new BigDecimal("4.8"), result.getList().get(0).getScore());
    }

    @Test
    void pageLeaderApplications_empty() {
        when(applyMapper.selectPage(any(), any())).thenReturn(Page.of(1, 20));

        assertEquals(0, service.pageLeaderApplications(1, 20, null, null, null, null).getList().size());
    }
}
