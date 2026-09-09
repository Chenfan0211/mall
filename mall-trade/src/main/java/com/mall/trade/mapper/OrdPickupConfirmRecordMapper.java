package com.mall.trade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.trade.entity.OrdPickupConfirmRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface OrdPickupConfirmRecordMapper extends BaseMapper<OrdPickupConfirmRecord> {
    @Select("SELECT * FROM ord_pickup_confirm_record WHERE order_item_id = #{orderItemId} "
            + "AND pickup_request_key = #{key} AND is_deleted = 0 FOR UPDATE")
    OrdPickupConfirmRecord selectByOrderItemAndKeyForUpdate(@Param("orderItemId") Long orderItemId,
            @Param("key") String key);
}
