package com.mall.supplier.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.supplier.entity.PurDeliveryItem;
import org.apache.ibatis.annotations.Select;

public interface PurDeliveryItemMapper extends BaseMapper<PurDeliveryItem> {

    @Select("SELECT * FROM pur_delivery_item WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    PurDeliveryItem selectByIdForUpdate(Long id);
}
