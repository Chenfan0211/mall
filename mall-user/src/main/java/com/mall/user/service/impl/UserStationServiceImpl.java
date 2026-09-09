package com.mall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.api.user.dto.UserStationDTO;
import com.mall.api.user.vo.UserStationQueryVO;
import com.mall.common.page.PageResult;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.user.convert.UserConvert;
import com.mall.user.entity.UsrStation;
import com.mall.user.mapper.UsrStationMapper;
import com.mall.user.service.UserStationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class UserStationServiceImpl extends UserReadSupport implements UserStationService {

    private static final Long STATION_OPEN = 1L;

    private final UsrStationMapper stationMapper;
    private final UserConvert userConvert;

    public UserStationServiceImpl(final UsrStationMapper stationMapper, final UserConvert userConvert) {
        this.stationMapper = stationMapper;
        this.userConvert = userConvert;
    }

    @Override
    public PageResult<UserStationDTO> pageStations(final UserStationQueryVO query) {
        final UserStationQueryVO safeQuery = query == null ? new UserStationQueryVO() : query;
        final LambdaQueryWrapper<UsrStation> wrapper = new LambdaQueryWrapper<UsrStation>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(UsrStation::getStationNo, safeQuery.getKeyword())
                        .or()
                        .like(UsrStation::getStationName, safeQuery.getKeyword())
                        .or()
                        .like(UsrStation::getAddress, safeQuery.getKeyword()))
                .eq(safeQuery.getCityId() != null, UsrStation::getCityId, safeQuery.getCityId())
                .eq(UsrStation::getStatus, STATION_OPEN)
                .apply(safeQuery.getPeriodId() != null,
                        "NOT EXISTS (SELECT 1 FROM usr_station_period_availability spa "
                                + "WHERE spa.station_id = usr_station.id AND spa.period_id = {0} "
                                + "AND spa.availability_status = 2 AND spa.is_deleted = 0)",
                        safeQuery.getPeriodId())
                .orderByDesc(UsrStation::getId);
        return toPage(safeQuery, stationMapper, wrapper, userConvert::toStationDTO);
    }

    @Override
    public UserStationDTO getStation(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "自提点ID不能为空");
        }
        final UsrStation station = stationMapper.selectById(id);
        if (station == null || !STATION_OPEN.equals(station.getStatus())) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "自提点不存在或未营业");
        }
        return userConvert.toStationDTO(station);
    }
}
