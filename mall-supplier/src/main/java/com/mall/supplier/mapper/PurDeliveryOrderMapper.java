package com.mall.supplier.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.supplier.entity.PurDeliveryOrder;
import org.apache.ibatis.annotations.Select;

public interface PurDeliveryOrderMapper extends BaseMapper<PurDeliveryOrder> {

    @Select("SELECT * FROM pur_delivery_order WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    PurDeliveryOrder selectByIdForUpdate(Long id);
}
