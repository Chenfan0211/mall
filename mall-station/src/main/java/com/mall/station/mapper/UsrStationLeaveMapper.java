package com.mall.station.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.station.entity.UsrStationLeave;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UsrStationLeaveMapper extends BaseMapper<UsrStationLeave> {

    @Select("SELECT * FROM usr_station_leave WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    UsrStationLeave selectByIdForUpdate(@Param("id") Long id);
}
