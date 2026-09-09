package com.mall.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.wms.entity.WmsInventory;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Param;

public interface WmsInventoryMapper extends BaseMapper<WmsInventory> {

    @Select("SELECT * FROM wms_inventory WHERE sku_id = #{skuId} AND is_deleted = 0 "
            + "AND inventory_status = 1 AND available_qty >= #{quantity} "
            + "ORDER BY id LIMIT 1 FOR UPDATE")
    WmsInventory selectAvailableForUpdate(@Param("skuId") Long skuId, @Param("quantity") Long quantity);

    @Update("UPDATE wms_inventory SET available_qty = available_qty - #{quantity}, "
            + "locked_qty = locked_qty + #{quantity}, version = version + 1, update_time = NOW() "
            + "WHERE id = #{inventoryId} AND is_deleted = 0 AND available_qty >= #{quantity}")
    int lockAvailable(@Param("inventoryId") Long inventoryId, @Param("quantity") Long quantity);

    @Update("UPDATE wms_inventory SET available_qty = available_qty + #{quantity}, "
            + "locked_qty = locked_qty - #{quantity}, version = version + 1, update_time = NOW() "
            + "WHERE id = #{inventoryId} AND is_deleted = 0 AND locked_qty >= #{quantity}")
    int releaseLocked(@Param("inventoryId") Long inventoryId, @Param("quantity") Long quantity);

    @Update("UPDATE wms_inventory SET in_stock_qty = in_stock_qty - #{quantity}, "
            + "locked_qty = locked_qty - #{quantity}, version = version + 1, update_time = NOW() "
            + "WHERE id = #{inventoryId} AND is_deleted = 0 AND in_stock_qty >= #{quantity} "
            + "AND locked_qty >= #{quantity}")
    int confirmSold(@Param("inventoryId") Long inventoryId, @Param("quantity") Long quantity);
}
