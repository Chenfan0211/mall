package com.mall.operation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.operation.entity.OpExceptionItem;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface OpExceptionItemMapper extends BaseMapper<OpExceptionItem> {

    @Select("""
            SELECT * FROM op_exception_item
            WHERE station_id = #{stationId} AND order_item_id = #{orderItemId} AND is_deleted = 0
            ORDER BY id FOR UPDATE
            """)
    List<OpExceptionItem> selectByOrderItemForUpdate(
            @Param("stationId") Long stationId,
            @Param("orderItemId") Long orderItemId);
}
