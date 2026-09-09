package com.mall.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.finance.entity.FinCommissionDetail;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface FinCommissionDetailMapper extends BaseMapper<FinCommissionDetail> {

    @Select("SELECT * FROM fin_commission_detail WHERE order_id = #{orderId} AND status = 20 AND is_deleted = 0 FOR UPDATE")
    List<FinCommissionDetail> selectForSettlement(@Param("orderId") Long orderId);

    @Select("""
            SELECT * FROM fin_commission_detail
            WHERE order_item_id = #{orderItemId}
              AND (#{orderId} IS NULL OR order_id = #{orderId})
              AND status IN (30, 40)
              AND is_deleted = 0
            FOR UPDATE
            """)
    List<FinCommissionDetail> selectForClawback(@Param("orderId") Long orderId,
            @Param("orderItemId") Long orderItemId);
}
