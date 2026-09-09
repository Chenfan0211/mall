package com.mall.supplier.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.supplier.entity.PurPurchaseItem;
import org.apache.ibatis.annotations.Select;

public interface PurPurchaseItemMapper extends BaseMapper<PurPurchaseItem> {

    @Select("SELECT * FROM pur_purchase_item WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    PurPurchaseItem selectByIdForUpdate(Long id);
}
