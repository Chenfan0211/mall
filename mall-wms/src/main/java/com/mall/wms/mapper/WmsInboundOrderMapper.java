package com.mall.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.wms.entity.WmsInboundOrder;
import org.apache.ibatis.annotations.Select;

public interface WmsInboundOrderMapper extends BaseMapper<WmsInboundOrder> {

    @Select("SELECT * FROM wms_inbound_order WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    WmsInboundOrder selectByIdForUpdate(Long id);
}
