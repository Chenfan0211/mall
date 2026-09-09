package com.mall.station.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.station.dto.StationDTO;
import com.mall.api.station.dto.StationLeaveDTO;
import com.mall.api.station.vo.StationLeaveAuditVO;
import com.mall.api.station.vo.StationLeaveApplyVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.security.MallLoginUser;
import com.mall.common.page.PageResult;
import com.mall.station.convert.StationConvert;
import com.mall.station.entity.SalePublishPeriod;
import com.mall.station.entity.UsrLeader;
import com.mall.station.entity.UsrStation;
import com.mall.station.entity.UsrStationLeave;
import com.mall.station.mapper.UsrStationPeriodAvailabilityMapper;
import com.mall.station.mapper.UsrLeaderMapper;
import com.mall.station.mapper.SalePublishPeriodMapper;
import com.mall.station.mapper.UsrStationLeaderMapper;
import com.mall.station.mapper.UsrStationLeaveMapper;
import com.mall.station.mapper.UsrStationMapper;
import com.mall.station.service.StationLeaveSubject;
import com.mall.station.service.StationLeaveSubjectResolver;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class StationBaseServiceImplTest {

    @Mock
    private UsrStationMapper stationMapper;

    @Mock
    private UsrLeaderMapper leaderMapper;

    @Mock
    private UsrStationLeaderMapper stationLeaderMapper;

    @Mock
    private UsrStationLeaveMapper stationLeaveMapper;

    @Mock
    private UsrStationPeriodAvailabilityMapper stationPeriodAvailabilityMapper;

    @Mock
    private SalePublishPeriodMapper periodMapper;

    @Mock
    private StationLeaveSubjectResolver leaveSubjectResolver;

    @Mock
    private StationConvert stationConvert;

    @Mock
    private OutboxPublisher outboxPublisher;

    @InjectMocks
    private StationBaseServiceImpl stationBaseService;

    @BeforeEach
    void setUpSecurity() {
        final MallLoginUser user = new MallLoginUser(700001L, "station", "role-workbench-h5", 4L, 720001L);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("station:leave:apply"),
                        new SimpleGrantedAuthority("station:leader-audit:approve"))));
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void pageStations_success() {
        final UsrStation station = new UsrStation();
        station.setId(720001L);
        station.setStationName("海珠测试自提点");
        final StationDTO stationDTO = new StationDTO();
        stationDTO.setId(720001L);
        stationDTO.setStationName("海珠测试自提点");
        final Page<UsrStation> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(station));
        when(stationMapper.selectPage(any(), any())).thenReturn(page);
        when(stationConvert.toStationDTO(station)).thenReturn(stationDTO);

        final PageResult<StationDTO> result = stationBaseService.pageStations(null);

        assertEquals(1L, result.getTotal());
        assertEquals("海珠测试自提点", result.getList().get(0).getStationName());
    }

    @Test
    void getStation_notFound_throwNotFound() {
        when(stationMapper.selectById(720999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> stationBaseService.getStation(720999L));
    }

    @Test
    void applyLeave_success() {
        final StationLeaveApplyVO request = new StationLeaveApplyVO();
        request.setPeriodId(750001L);
        request.setIdempotentKey("LEAVE-REQUEST-1");
        request.setStartTime(LocalDateTime.now().plusDays(1L));
        request.setEndTime(LocalDateTime.now().plusDays(2L));
        request.setReason("门店装修");
        final UsrStation station = new UsrStation();
        station.setId(720001L);
        station.setCityId(440100L);
        final UsrLeader leader = new UsrLeader();
        leader.setId(730001L);
        final SalePublishPeriod period = new SalePublishPeriod();
        period.setId(750001L);
        period.setCityId(440100L);
        final StationLeaveDTO leaveDTO = new StationLeaveDTO();
        leaveDTO.setStationId(720001L);
        leaveDTO.setAuditStatus(10L);
        when(stationMapper.selectByIdForUpdate(720001L)).thenReturn(station);
        when(leaderMapper.selectById(730001L)).thenReturn(leader);
        when(periodMapper.selectById(750001L)).thenReturn(period);
        when(leaveSubjectResolver.resolve()).thenReturn(new StationLeaveSubject(720001L, 730001L));
        when(stationLeaderMapper.selectCount(any())).thenReturn(1L);
        when(stationLeaveMapper.selectOne(any())).thenReturn(null);
        when(stationLeaveMapper.selectCount(any())).thenReturn(0L);
        when(stationLeaveMapper.insert(any(UsrStationLeave.class))).thenReturn(1);
        when(stationConvert.toStationLeaveDTO(any())).thenReturn(leaveDTO);

        final StationLeaveDTO result = stationBaseService.applyLeave(request);

        assertEquals(10L, result.getAuditStatus());
        final ArgumentCaptor<UsrStationLeave> leave = ArgumentCaptor.forClass(UsrStationLeave.class);
        verify(stationLeaveMapper).insert(leave.capture());
        assertEquals(720001L, leave.getValue().getStationId());
        assertEquals(730001L, leave.getValue().getLeaderId());
        assertEquals(750001L, leave.getValue().getPeriodId());
        final ArgumentCaptor<EventEnvelope> audit = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(audit.capture());
        assertEquals("OPERATION_AUDIT", audit.getValue().getEventType());
    }

    @Test
    void applyLeave_sameIdempotentKeyWithDifferentPayload_returnsConflict() {
        final StationLeaveApplyVO request = new StationLeaveApplyVO();
        request.setPeriodId(750001L);
        request.setIdempotentKey("LEAVE-REQUEST-1");
        request.setStartTime(LocalDateTime.of(2026, 9, 10, 9, 0));
        request.setEndTime(LocalDateTime.of(2026, 9, 11, 9, 0));
        request.setReason("门店装修");
        final UsrStation station = new UsrStation();
        station.setId(720001L);
        station.setCityId(440100L);
        final UsrLeader leader = new UsrLeader();
        leader.setId(730001L);
        final SalePublishPeriod period = new SalePublishPeriod();
        period.setId(750001L);
        period.setCityId(440100L);
        final UsrStationLeave existing = new UsrStationLeave();
        existing.setId(721100L);
        existing.setPeriodId(750001L);
        existing.setIdempotentKey("LEAVE-REQUEST-1");
        existing.setStartTime(request.getStartTime());
        existing.setEndTime(request.getEndTime());
        existing.setReason("其他原因");
        when(stationMapper.selectByIdForUpdate(720001L)).thenReturn(station);
        when(leaderMapper.selectById(730001L)).thenReturn(leader);
        when(periodMapper.selectById(750001L)).thenReturn(period);
        when(leaveSubjectResolver.resolve()).thenReturn(new StationLeaveSubject(720001L, 730001L));
        when(stationLeaderMapper.selectCount(any())).thenReturn(1L);
        when(stationLeaveMapper.selectOne(any())).thenReturn(existing);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> stationBaseService.applyLeave(request));

        assertEquals("409", exception.getErrorCode().getCode());
        verify(stationLeaveMapper, never()).insert(any(UsrStationLeave.class));
    }

    @Test
    void auditLeave_approvedUpdatesPeriodAvailabilityInSameDomainCommand() {
        final UsrStationLeave leave = new UsrStationLeave();
        leave.setId(721101L);
        leave.setLeaveNo("LV-721101");
        leave.setStationId(720001L);
        leave.setPeriodId(750001L);
        leave.setReason("门店装修");
        leave.setAuditStatus(10L);
        final UsrStation station = new UsrStation();
        station.setId(720001L);
        final StationLeaveAuditVO request = new StationLeaveAuditVO();
        request.setApproved(true);
        request.setRemark("审核通过");
        final StationLeaveDTO dto = new StationLeaveDTO();
        dto.setId(721101L);
        dto.setAuditStatus(20L);
        when(stationLeaveMapper.selectByIdForUpdate(721101L)).thenReturn(leave);
        when(stationMapper.selectByIdForUpdate(720001L)).thenReturn(station);
        when(stationPeriodAvailabilityMapper.upsertUnavailable(
                org.mockito.ArgumentMatchers.eq(720001L),
                org.mockito.ArgumentMatchers.eq(750001L),
                org.mockito.ArgumentMatchers.eq(721101L),
                org.mockito.ArgumentMatchers.eq("门店装修"), any())).thenReturn(1);
        when(stationLeaveMapper.updateById(leave)).thenReturn(1);
        when(stationConvert.toStationLeaveDTO(leave)).thenReturn(dto);

        final StationLeaveDTO result = stationBaseService.auditLeave(721101L, request);

        assertEquals(20L, result.getAuditStatus());
        verify(stationPeriodAvailabilityMapper).upsertUnavailable(
                org.mockito.ArgumentMatchers.eq(720001L),
                org.mockito.ArgumentMatchers.eq(750001L),
                org.mockito.ArgumentMatchers.eq(721101L),
                org.mockito.ArgumentMatchers.eq("门店装修"), any());
        final ArgumentCaptor<EventEnvelope> audit = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(audit.capture());
        assertEquals("OPERATION_AUDIT", audit.getValue().getEventType());
    }

    @Test
    void cancelLeave_waitAudit_success() {
        final UsrStationLeave leave = new UsrStationLeave();
        leave.setId(721101L);
        leave.setAuditStatus(10L);
        final StationLeaveDTO leaveDTO = new StationLeaveDTO();
        leaveDTO.setId(721101L);
        leaveDTO.setAuditStatus(40L);
        when(stationLeaveMapper.selectById(721101L)).thenReturn(leave);
        when(stationLeaveMapper.updateById(leave)).thenReturn(1);
        when(stationConvert.toStationLeaveDTO(leave)).thenReturn(leaveDTO);

        final StationLeaveDTO result = stationBaseService.cancelLeave(721101L);

        assertEquals(40L, result.getAuditStatus());
    }
}
