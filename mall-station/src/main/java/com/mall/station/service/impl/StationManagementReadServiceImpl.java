package com.mall.station.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.page.PageResult;
import com.mall.station.dto.LeaderApplicationDTO;
import com.mall.station.dto.LeaderScoreDTO;
import com.mall.station.entity.UsrStationApply;
import com.mall.station.mapper.LeaderScoreMapper;
import com.mall.station.mapper.UsrStationApplyMapper;
import com.mall.station.service.StationManagementReadService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class StationManagementReadServiceImpl implements StationManagementReadService {
    private final UsrStationApplyMapper applyMapper;
    private final LeaderScoreMapper leaderScoreMapper;

    public StationManagementReadServiceImpl(final UsrStationApplyMapper applyMapper,
                                             final LeaderScoreMapper leaderScoreMapper) {
        this.applyMapper = applyMapper;
        this.leaderScoreMapper = leaderScoreMapper;
    }

    @Override
    public PageResult<LeaderApplicationDTO> pageLeaderApplications(final long pageNum, final long pageSize,
                                                                    final String keyword, final Long cityId,
                                                                    final Long stationId, final Long status) {
        final LambdaQueryWrapper<UsrStationApply> wrapper = new LambdaQueryWrapper<UsrStationApply>()
                .eq(UsrStationApply::getApplyType, 1L)
                .eq(cityId != null, UsrStationApply::getCityId, cityId)
                .eq(stationId != null, UsrStationApply::getStationId, stationId)
                .eq(status != null, UsrStationApply::getStatus, status)
                .and(StringUtils.hasText(keyword), q -> q.like(UsrStationApply::getApplyNo, keyword)
                        .or().like(UsrStationApply::getContactName, keyword)
                        .or().like(UsrStationApply::getStoreName, keyword))
                .orderByDesc(UsrStationApply::getCreateTime);
        final Page<UsrStationApply> page = applyMapper.selectPage(Page.of(Math.max(1, pageNum), Math.min(200, Math.max(1, pageSize))), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(row -> new LeaderApplicationDTO(
                row.getId(), row.getApplyNo(), row.getUserId(), row.getCityId(), row.getStationId(), row.getApplyType(),
                row.getContactName(), maskMobile(row.getContactMobile()), row.getStoreName(), row.getStoreAddress(),
                row.getApplyReason(), row.getStatus(), row.getRejectReason(), row.getAuditTime(), row.getCreateTime())).toList());
    }

    @Override
    public PageResult<LeaderScoreDTO> pageLeaderScores(final long pageNum, final long pageSize, final String keyword,
                                                        final Long cityId, final Long stationId) {
        final IPage<LeaderScoreDTO> page = leaderScoreMapper.selectLeaderScores(
                Page.of(Math.max(1, pageNum), Math.min(200, Math.max(1, pageSize))), keyword, cityId, stationId);
        return PageResult.of(page.getTotal(), page.getRecords());
    }

    private String maskMobile(final String mobile) {
        if (!StringUtils.hasText(mobile) || mobile.length() < 7) return mobile;
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }
}
