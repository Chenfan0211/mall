package com.mall.supplier.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.supplier.entity.PurPurchaseOrder;
import org.apache.ibatis.annotations.Select;

public interface PurPurchaseOrderMapper extends BaseMapper<PurPurchaseOrder> {

    @Select("SELECT * FROM pur_purchase_order WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    PurPurchaseOrder selectByIdForUpdate(Long id);
}
