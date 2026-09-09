package com.mall.sale.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.sale.entity.SalePublishPeriod;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface SalePublishPeriodMapper extends BaseMapper<SalePublishPeriod> {

    @Select("SELECT * FROM sale_publish_period WHERE period_no = #{periodNo} AND is_deleted = 0 FOR UPDATE")
    SalePublishPeriod selectByPeriodNoForUpdate(@Param("periodNo") String periodNo);

    @Update("UPDATE sale_publish_period SET status = 40, update_time = #{updateTime} "
            + "WHERE id = #{id} AND status = 20 AND actual_cutoff_time <= #{updateTime} AND is_deleted = 0")
    int closePublishedPeriod(@Param("id") Long id, @Param("updateTime") LocalDateTime updateTime);
}
