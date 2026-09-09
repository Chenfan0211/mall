package com.mall.trade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.trade.entity.OrdOrder;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Select;

public interface OrdOrderMapper extends BaseMapper<OrdOrder> {

    @Select("SELECT * FROM ord_order WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    OrdOrder selectByIdForUpdate(@Param("id") Long id);

    @Update("UPDATE ord_order SET trade_status = 20, pay_status = 30, pay_time = #{payTime}, "
            + "inventory_lock_status = 60, inventory_lock_last_error = NULL, "
            + "update_time = NOW() WHERE id = #{id} AND trade_status = 10 AND pay_status = 10 "
            + "AND inventory_lock_status = 20 AND is_deleted = 0")
    int markPaidIfWaiting(@Param("id") Long id, @Param("payTime") LocalDateTime payTime);

    @Update("UPDATE ord_order SET trade_status = 30, pay_status = 10, cancel_reason = #{reason}, "
            + "inventory_lock_status = 70, inventory_lock_next_retry_time = NULL, "
            + "inventory_lock_last_error = NULL, update_time = NOW() "
            + "WHERE id = #{id} AND trade_status = 10 AND pay_status = 10 AND is_deleted = 0")
    int closeTimeoutIfWaiting(@Param("id") Long id, @Param("reason") String reason);

    @Update("UPDATE ord_order SET inventory_lock_status = 40, inventory_lock_retry_count = 0, "
            + "inventory_lock_next_retry_time = NULL, inventory_lock_last_error = NULL, update_time = NOW() "
            + "WHERE order_no = #{orderNo} AND inventory_lock_status IN (20, 50, 70) AND is_deleted = 0")
    int markInventoryReleased(@Param("orderNo") String orderNo);

    @Update("UPDATE ord_order SET inventory_lock_status = 30, inventory_lock_retry_count = 0, "
            + "inventory_lock_next_retry_time = NULL, inventory_lock_last_error = NULL, update_time = NOW() "
            + "WHERE order_no = #{orderNo} AND inventory_lock_status IN (20, 60) AND is_deleted = 0")
    int markInventorySold(@Param("orderNo") String orderNo);

    @Update("UPDATE ord_order SET inventory_lock_status = 20, inventory_lock_retry_count = 0, "
            + "inventory_lock_next_retry_time = NULL, inventory_lock_last_error = NULL, update_time = NOW() "
            + "WHERE order_no = #{orderNo} AND inventory_lock_status = 10 AND is_deleted = 0")
    int markInventoryLocked(@Param("orderNo") String orderNo);

    @Update("UPDATE ord_order SET inventory_lock_status = 80, trade_status = 30, pay_status = 10, "
            + "cancel_reason = '库存锁定失败', inventory_lock_next_retry_time = NULL, "
            + "inventory_lock_last_error = #{reason}, update_time = NOW() "
            + "WHERE order_no = #{orderNo} AND inventory_lock_status = 10 AND is_deleted = 0")
    int markInventoryLockFailed(@Param("orderNo") String orderNo, @Param("reason") String reason);

    @Update("UPDATE ord_order SET inventory_lock_status = 70, inventory_lock_retry_count = inventory_lock_retry_count + 1, "
            + "inventory_lock_next_retry_time = NULL, inventory_lock_last_error = NULL, update_time = NOW() "
            + "WHERE order_no = #{orderNo} AND inventory_lock_status = 50 AND is_deleted = 0")
    int requestInventoryReleaseRetry(@Param("orderNo") String orderNo);

    @Update("UPDATE ord_order SET inventory_lock_retry_count = inventory_lock_retry_count + 1, "
            + "inventory_lock_next_retry_time = #{nextRetryTime}, inventory_lock_last_error = #{error}, "
            + "update_time = NOW() WHERE order_no = #{orderNo} AND inventory_lock_status = #{expectedStatus} "
            + "AND inventory_lock_retry_count < 3 AND is_deleted = 0")
    int recordInventoryRetryFailure(@Param("orderNo") String orderNo,
            @Param("expectedStatus") Long expectedStatus, @Param("error") String error,
            @Param("nextRetryTime") LocalDateTime nextRetryTime);
}
