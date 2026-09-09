package com.mall.user.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.mall.api.station.StationPeriodAvailability;
import com.mall.common.exception.BusinessException;
import com.mall.user.entity.SalePublishPeriod;
import com.mall.user.entity.UsrLeader;
import com.mall.user.entity.UsrStation;
import com.mall.user.entity.UsrStationLeader;
import com.mall.user.entity.UsrStationPeriodAvailability;
import com.mall.user.mapper.SalePublishPeriodMapper;
import com.mall.user.mapper.UsrLeaderMapper;
import com.mall.user.mapper.UsrStationLeaderMapper;
import com.mall.user.mapper.UsrStationLeaveMapper;
import com.mall.user.mapper.UsrStationMapper;
import com.mall.user.mapper.UsrStationPeriodAvailabilityMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserStationPeriodAvailabilityReaderTest {

    @Mock
    private UsrStationMapper stationMapper;
    @Mock
    private UsrStationLeaderMapper stationLeaderMapper;
    @Mock
    private UsrLeaderMapper leaderMapper;
    @Mock
    private UsrStationLeaveMapper stationLeaveMapper;
    @Mock
    private SalePublishPeriodMapper periodMapper;
    @Mock
    private UsrStationPeriodAvailabilityMapper stationPeriodAvailabilityMapper;
    @InjectMocks
    private UserStationPeriodAvailabilityReader reader;

    @Test
    void requireAvailable_derivesCityRegionAndLeaderFromAuthorityRecords() {
        final UsrStation station = new UsrStation();
        station.setId(720001L);
        station.setCityId(440100L);
        station.setStatus(1L);
        final SalePublishPeriod period = new SalePublishPeriod();
        period.setId(750001L);
        period.setCityId(440100L);
        period.setRegionId(4401L);
        final UsrStationLeader binding = new UsrStationLeader();
        binding.setLeaderId(730001L);
        final UsrLeader leader = new UsrLeader();
        leader.setId(730001L);
        leader.setStatus(1L);
        when(stationMapper.selectById(720001L)).thenReturn(station);
        when(periodMapper.selectById(750001L)).thenReturn(period);
        when(stationLeaveMapper.selectCount(any())).thenReturn(0L);
        when(stationLeaderMapper.selectList(any())).thenReturn(List.of(binding));
        when(leaderMapper.selectById(730001L)).thenReturn(leader);

        final StationPeriodAvailability result = reader.requireAvailable(720001L, 750001L);

        assertEquals(440100L, result.cityId());
        assertEquals(4401L, result.regionId());
        assertEquals(730001L, result.leaderId());
    }

    @Test
    void requireAvailable_approvedLeave_rejectsNewTransaction() {
        final UsrStation station = new UsrStation();
        station.setId(720001L);
        station.setCityId(440100L);
        station.setStatus(1L);
        final SalePublishPeriod period = new SalePublishPeriod();
        period.setId(750001L);
        period.setCityId(440100L);
        when(stationMapper.selectById(720001L)).thenReturn(station);
        when(periodMapper.selectById(750001L)).thenReturn(period);
        when(stationLeaveMapper.selectCount(any())).thenReturn(1L);

        assertThrows(BusinessException.class, () -> reader.requireAvailable(720001L, 750001L));
    }

    @Test
    void requireAvailable_periodAvailabilityClosed_rejectsNewTransaction() {
        final UsrStation station = new UsrStation();
        station.setId(720001L);
        station.setCityId(440100L);
        station.setStatus(1L);
        final SalePublishPeriod period = new SalePublishPeriod();
        period.setId(750001L);
        period.setCityId(440100L);
        period.setRegionId(4401L);
        final UsrStationPeriodAvailability availability = new UsrStationPeriodAvailability();
        availability.setStationId(720001L);
        availability.setPeriodId(750001L);
        availability.setAvailabilityStatus(2L);
        when(stationMapper.selectById(720001L)).thenReturn(station);
        when(periodMapper.selectById(750001L)).thenReturn(period);
        when(stationPeriodAvailabilityMapper.selectOne(any())).thenReturn(availability);
        assertThrows(BusinessException.class, () -> reader.requireAvailable(720001L, 750001L));
    }
}
