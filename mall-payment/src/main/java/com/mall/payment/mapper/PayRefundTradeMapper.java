package com.mall.payment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.payment.entity.PayRefundTrade;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface PayRefundTradeMapper extends BaseMapper<PayRefundTrade> {

    @Select("SELECT * FROM pay_refund_trade WHERE refund_status IN (20, 40) "
            + "AND is_deleted = 0 ORDER BY id LIMIT #{limit}")
    List<PayRefundTrade> selectRecoverableRefunds(@Param("limit") int limit);

    @Select("SELECT * FROM pay_refund_trade WHERE refund_no = #{refundNo} AND is_deleted = 0 FOR UPDATE")
    PayRefundTrade selectByRefundNoForUpdate(@Param("refundNo") String refundNo);

    @Select("SELECT * FROM pay_refund_trade WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    PayRefundTrade selectByIdForUpdate(@Param("id") Long id);

    @Select("SELECT * FROM pay_refund_trade WHERE after_sale_id = #{afterSaleId} "
            + "AND order_item_id = #{orderItemId} AND is_deleted = 0 FOR UPDATE")
    PayRefundTrade selectByAfterSaleIdAndOrderItemIdForUpdate(@Param("afterSaleId") Long afterSaleId,
            @Param("orderItemId") Long orderItemId);

    @Select("SELECT * FROM pay_refund_trade WHERE idempotent_key = #{idempotentKey} "
            + "AND is_deleted = 0 FOR UPDATE")
    PayRefundTrade selectByIdempotentKeyForUpdate(@Param("idempotentKey") String idempotentKey);

    @Update("""
            UPDATE pay_refund_trade
            SET refund_status = #{status},
                channel_refund_no = #{channelRefundNo},
                refund_time = CASE WHEN #{status} = 30 THEN #{updateTime} ELSE NULL END,
                fail_reason = #{failReason},
                update_time = #{updateTime}
            WHERE id = #{id}
              AND is_deleted = 0
              AND refund_status IN (10, 20)
            """)
    int updateStatusIfActive(@Param("id") Long id, @Param("status") Long status,
            @Param("channelRefundNo") String channelRefundNo, @Param("failReason") String failReason,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("""
            UPDATE pay_refund_trade
            SET refund_status = 20,
                fail_reason = NULL,
                update_time = #{updateTime}
            WHERE id = #{id}
              AND is_deleted = 0
              AND refund_status = 10
            """)
    int claimWaitingForSubmission(@Param("id") Long id, @Param("updateTime") LocalDateTime updateTime);

    @Update("""
            UPDATE pay_refund_trade
            SET idempotent_key = #{idempotentKey},
                refund_status = 10,
                channel_refund_no = NULL,
                refund_time = NULL,
                fail_reason = NULL,
                update_time = #{updateTime}
            WHERE id = #{id}
              AND is_deleted = 0
              AND refund_status = 40
            """)
    int updateFailedStatusToWait(@Param("id") Long id, @Param("idempotentKey") String idempotentKey,
            @Param("updateTime") LocalDateTime updateTime);
}
