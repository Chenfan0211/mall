package com.mall.aftersale.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.aftersale.entity.AfsAfterSale;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface AfsAfterSaleMapper extends BaseMapper<AfsAfterSale> {

    @Select("SELECT * FROM afs_after_sale WHERE user_id = #{userId} "
            + "AND idempotent_key = #{idempotentKey} AND is_deleted = 0 LIMIT 1")
    AfsAfterSale selectByUserIdAndIdempotentKey(@Param("userId") Long userId,
            @Param("idempotentKey") String idempotentKey);

    @Update("UPDATE afs_after_sale SET status = #{nextStatus}, update_time = #{updateTime} "
            + "WHERE id = #{id} AND status = #{expectedStatus} AND is_deleted = 0")
    int compareAndSetStatus(@Param("id") Long id, @Param("expectedStatus") Long expectedStatus,
            @Param("nextStatus") Long nextStatus, @Param("updateTime") LocalDateTime updateTime);

    @Select("SELECT * FROM afs_after_sale WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    AfsAfterSale selectByIdForUpdate(@Param("id") Long id);

    @Update("UPDATE afs_after_sale SET current_refund_no = #{refundNo}, update_time = #{updateTime} "
            + "WHERE id = #{id} AND status = 35 AND (current_refund_no IS NULL OR current_refund_no = #{refundNo}) "
            + "AND is_deleted = 0")
    int bindRefundNoIfProcessing(@Param("id") Long id, @Param("refundNo") String refundNo,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE afs_after_sale SET status = #{nextStatus}, update_time = #{updateTime} "
            + "WHERE id = #{id} AND status = #{expectedStatus} AND current_refund_no = #{refundNo} "
            + "AND is_deleted = 0")
    int compareAndSetRefundStatus(@Param("id") Long id, @Param("expectedStatus") Long expectedStatus,
            @Param("nextStatus") Long nextStatus, @Param("refundNo") String refundNo,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE afs_after_sale SET reservation_confirm_status = #{nextStatus}, "
            + "reservation_confirm_fail_reason = #{failReason}, "
            + "reservation_confirm_time = CASE WHEN #{nextStatus} = 20 THEN #{updateTime} ELSE NULL END, "
            + "update_time = #{updateTime} WHERE id = #{id} "
            + "AND reservation_confirm_status = #{expectedStatus} AND is_deleted = 0")
    int compareAndSetReservationConfirmStatus(@Param("id") Long id,
            @Param("expectedStatus") Long expectedStatus, @Param("nextStatus") Long nextStatus,
            @Param("failReason") String failReason, @Param("updateTime") LocalDateTime updateTime);
}
