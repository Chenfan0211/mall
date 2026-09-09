package com.mall.station.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.station.entity.UsrStation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UsrStationMapper extends BaseMapper<UsrStation> {

    @Select("SELECT * FROM usr_station WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    UsrStation selectByIdForUpdate(@Param("id") Long id);
}
