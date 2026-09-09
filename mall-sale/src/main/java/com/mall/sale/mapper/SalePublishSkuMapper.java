package com.mall.sale.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.sale.entity.SalePublishSku;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface SalePublishSkuMapper extends BaseMapper<SalePublishSku> {

    @Update("UPDATE sale_publish_sku SET locked_qty = locked_qty + #{quantity}, update_time = NOW() "
            + "WHERE period_id = #{periodId} AND sku_id = #{skuId} AND status = 1 AND is_deleted = 0 "
            + "AND planned_stock_qty >= sold_qty + locked_qty + #{quantity}")
    int increaseLocked(@Param("periodId") Long periodId, @Param("skuId") Long skuId,
            @Param("quantity") Long quantity);

    @Update("UPDATE sale_publish_sku SET locked_qty = locked_qty - #{quantity}, update_time = NOW() "
            + "WHERE period_id = #{periodId} AND sku_id = #{skuId} AND is_deleted = 0 "
            + "AND locked_qty >= #{quantity}")
    int decreaseLocked(@Param("periodId") Long periodId, @Param("skuId") Long skuId,
            @Param("quantity") Long quantity);

    @Update("UPDATE sale_publish_sku SET locked_qty = locked_qty - #{quantity}, "
            + "sold_qty = sold_qty + #{quantity}, update_time = NOW() "
            + "WHERE period_id = #{periodId} AND sku_id = #{skuId} AND is_deleted = 0 "
            + "AND locked_qty >= #{quantity} AND planned_stock_qty >= sold_qty + #{quantity}")
    int moveLockedToSold(@Param("periodId") Long periodId, @Param("skuId") Long skuId,
            @Param("quantity") Long quantity);
}
