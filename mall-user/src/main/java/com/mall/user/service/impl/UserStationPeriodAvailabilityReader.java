package com.mall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.api.station.StationPeriodAvailability;
import com.mall.api.station.StationPeriodAvailabilityReader;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.user.entity.SalePublishPeriod;
import com.mall.user.entity.UsrLeader;
import com.mall.user.entity.UsrStation;
import com.mall.user.entity.UsrStationLeader;
import com.mall.user.entity.UsrStationLeave;
import com.mall.user.entity.UsrStationPeriodAvailability;
import com.mall.user.mapper.SalePublishPeriodMapper;
import com.mall.user.mapper.UsrLeaderMapper;
import com.mall.user.mapper.UsrStationLeaderMapper;
import com.mall.user.mapper.UsrStationLeaveMapper;
import com.mall.user.mapper.UsrStationMapper;
import com.mall.user.mapper.UsrStationPeriodAvailabilityMapper;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class UserStationPeriodAvailabilityReader implements StationPeriodAvailabilityReader {

    private static final Long STATION_OPEN = 1L;
    private static final Long LEADER_ENABLED = 1L;
    private static final Long BIND_ACTIVE = 1L;
    private static final Long LEAVE_APPROVED = 20L;
    private static final Long PERIOD_UNAVAILABLE = 2L;

    private final UsrStationMapper stationMapper;
    private final UsrStationLeaderMapper stationLeaderMapper;
    private final UsrLeaderMapper leaderMapper;
    private final UsrStationLeaveMapper stationLeaveMapper;
    private final SalePublishPeriodMapper periodMapper;
    private final UsrStationPeriodAvailabilityMapper stationPeriodAvailabilityMapper;

    public UserStationPeriodAvailabilityReader(
            final UsrStationMapper stationMapper,
            final UsrStationLeaderMapper stationLeaderMapper,
            final UsrLeaderMapper leaderMapper,
            final UsrStationLeaveMapper stationLeaveMapper,
            final SalePublishPeriodMapper periodMapper,
            final UsrStationPeriodAvailabilityMapper stationPeriodAvailabilityMapper) {
        this.stationMapper = stationMapper;
        this.stationLeaderMapper = stationLeaderMapper;
        this.leaderMapper = leaderMapper;
        this.stationLeaveMapper = stationLeaveMapper;
        this.periodMapper = periodMapper;
        this.stationPeriodAvailabilityMapper = stationPeriodAvailabilityMapper;
    }

    @Override
    public StationPeriodAvailability requireAvailable(final Long stationId, final Long periodId) {
        if (stationId == null || periodId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "自提点和团期不能为空");
        }
        final UsrStation station = stationMapper.selectById(stationId);
        if (station == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "自提点不存在");
        }
        if (!STATION_OPEN.equals(station.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "自提点未营业");
        }
        final SalePublishPeriod period = periodMapper.selectById(periodId);
        if (period == null || !Objects.equals(station.getCityId(), period.getCityId())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "自提点与团期城市不一致");
        }
        final UsrStationPeriodAvailability availability = stationPeriodAvailabilityMapper.selectOne(
                new LambdaQueryWrapper<UsrStationPeriodAvailability>()
                        .eq(UsrStationPeriodAvailability::getStationId, stationId)
                        .eq(UsrStationPeriodAvailability::getPeriodId, periodId));
        if (availability != null && PERIOD_UNAVAILABLE.equals(availability.getAvailabilityStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "自提点该团期休假中");
        }
        if (stationLeaveMapper.selectCount(new LambdaQueryWrapper<UsrStationLeave>()
                .eq(UsrStationLeave::getStationId, stationId)
                .eq(UsrStationLeave::getPeriodId, periodId)
                .eq(UsrStationLeave::getAuditStatus, LEAVE_APPROVED)) > 0L) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "自提点该团期休假中");
        }
        final List<UsrStationLeader> bindings = stationLeaderMapper.selectList(
                new LambdaQueryWrapper<UsrStationLeader>()
                        .eq(UsrStationLeader::getStationId, stationId)
                        .eq(UsrStationLeader::getBindStatus, BIND_ACTIVE));
        if (bindings.size() != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "自提点团长归属不唯一或不存在");
        }
        final UsrLeader leader = leaderMapper.selectById(bindings.get(0).getLeaderId());
        if (leader == null || !LEADER_ENABLED.equals(leader.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "自提点团长未启用");
        }
        return new StationPeriodAvailability(stationId, station.getCityId(), period.getRegionId(), leader.getId(), periodId);
    }
}
