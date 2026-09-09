package com.mall.station.service;

import com.mall.common.page.PageResult;
import com.mall.station.dto.LeaderApplicationDTO;
import com.mall.station.dto.LeaderScoreDTO;

public interface StationManagementReadService {
    PageResult<LeaderApplicationDTO> pageLeaderApplications(long pageNum, long pageSize, String keyword,
                                                             Long cityId, Long stationId, Long status);
    PageResult<LeaderScoreDTO> pageLeaderScores(long pageNum, long pageSize, String keyword,
                                                 Long cityId, Long stationId);
}
