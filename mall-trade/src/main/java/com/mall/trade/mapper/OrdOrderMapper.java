package com.mall.trade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.trade.entity.OrdOrder;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface OrdOrderMapper extends BaseMapper<OrdOrder> {

    @Update("UPDATE ord_order SET trade_status = 20, pay_status = 30, pay_time = #{payTime}, "
            + "update_time = NOW() WHERE id = #{id} AND trade_status = 10 AND pay_status = 10 AND is_deleted = 0")
    int markPaidIfWaiting(@Param("id") Long id, @Param("payTime") LocalDateTime payTime);
}
