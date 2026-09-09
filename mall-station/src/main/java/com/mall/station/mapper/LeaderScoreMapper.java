package com.mall.station.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.station.dto.LeaderScoreDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LeaderScoreMapper {
    IPage<LeaderScoreDTO> selectLeaderScores(Page<LeaderScoreDTO> page,
                                              @Param("keyword") String keyword,
                                              @Param("cityId") Long cityId,
                                              @Param("stationId") Long stationId);
}
