package com.mall.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.wms.entity.WmsInboundItem;
import org.apache.ibatis.annotations.Select;

public interface WmsInboundItemMapper extends BaseMapper<WmsInboundItem> {

    @Select("SELECT * FROM wms_inbound_item WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    WmsInboundItem selectByIdForUpdate(Long id);
}
