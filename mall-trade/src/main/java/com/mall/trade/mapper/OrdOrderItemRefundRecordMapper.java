package com.mall.trade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.trade.entity.OrdOrderItemRefundRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface OrdOrderItemRefundRecordMapper extends BaseMapper<OrdOrderItemRefundRecord> {

    @Select("SELECT * FROM ord_order_item_refund_record WHERE refund_no = #{refundNo} "
            + "AND order_item_id = #{orderItemId} AND is_deleted = 0")
    OrdOrderItemRefundRecord selectByRefundNoAndOrderItemId(@Param("refundNo") String refundNo,
            @Param("orderItemId") Long orderItemId);
}
