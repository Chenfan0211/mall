package com.mall.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.wms.entity.WmsInventoryLock;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface WmsInventoryLockMapper extends BaseMapper<WmsInventoryLock> {

    @Select("SELECT * FROM wms_inventory_lock WHERE biz_no = #{bizNo} AND biz_type = 1 "
            + "AND lock_status = 10 AND is_deleted = 0 FOR UPDATE")
    List<WmsInventoryLock> selectActiveByBizNoForUpdate(@Param("bizNo") String bizNo);

    @Select("SELECT lock_record.* FROM wms_inventory_lock lock_record "
            + "LEFT JOIN ord_order order_record ON order_record.order_no = lock_record.biz_no "
            + "AND order_record.is_deleted = 0 WHERE lock_record.biz_type = 1 "
            + "AND lock_record.lock_status = 10 AND lock_record.create_time <= DATE_SUB(NOW(), INTERVAL 15 MINUTE) "
            + "AND order_record.id IS NULL AND lock_record.is_deleted = 0 FOR UPDATE")
    List<WmsInventoryLock> selectOrphanActiveForUpdate();
}
