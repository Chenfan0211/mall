package com.mall.payment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.payment.entity.PayTrade;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.List;
import java.util.Map;

public interface PayTradeMapper extends BaseMapper<PayTrade> {

    /** Locks the order row before creating the first payment trade. A missing pay_trade row
     * cannot serialize concurrent first-time payment requests by itself. */
    @Select("SELECT inventory_lock_status FROM ord_order WHERE id = #{orderId} AND is_deleted = 0 FOR UPDATE")
    Long lockOrderForPayment(@Param("orderId") Long orderId);

    @Select("""
            SELECT period_id AS periodId, sku_id AS skuId, SUM(qty) AS quantity
            FROM ord_order_item
            WHERE order_id = #{orderId} AND is_deleted = 0
            GROUP BY period_id, sku_id
            ORDER BY period_id, sku_id
            """)
    List<Map<String, Object>> selectInventoryItemsByOrderId(@Param("orderId") Long orderId);

    @Select("""
            SELECT * FROM pay_trade
            WHERE order_id = #{orderId} AND is_deleted = 0
            ORDER BY id DESC
            LIMIT 1
            FOR UPDATE
            """)
    PayTrade selectByOrderIdForUpdate(@Param("orderId") Long orderId);

    @Select("""
            SELECT * FROM pay_trade
            WHERE pay_no = #{payNo} AND is_deleted = 0
            FOR UPDATE
            """)
    PayTrade selectByPayNoForUpdate(@Param("payNo") String payNo);

    @Select("""
            SELECT * FROM pay_trade
            WHERE order_no = #{orderNo} AND is_deleted = 0
            ORDER BY id DESC
            LIMIT 1
            FOR UPDATE
            """)
    PayTrade selectByOrderNoForUpdate(@Param("orderNo") String orderNo);

    @Select("""
            SELECT p.* FROM pay_trade p
            INNER JOIN ord_order o ON o.id = p.order_id AND o.is_deleted = 0
            WHERE p.pay_no = #{payNo} AND o.user_id = #{userId} AND p.is_deleted = 0
            LIMIT 1
            """)
    PayTrade selectByPayNoAndUserId(@Param("payNo") String payNo, @Param("userId") Long userId);

    @Select("""
            SELECT p.* FROM pay_trade p
            INNER JOIN ord_order o ON o.id = p.order_id AND o.is_deleted = 0
            WHERE p.order_id = #{orderId} AND p.pay_no = #{payNo}
              AND o.user_id = #{userId} AND p.is_deleted = 0
            LIMIT 1
            FOR UPDATE
            """)
    PayTrade selectByOrderAndPayNoAndUserIdForUpdate(@Param("orderId") Long orderId,
            @Param("payNo") String payNo, @Param("userId") Long userId);

    @Update("""
            UPDATE pay_trade
            SET sandbox_confirm_key = #{idempotentKey}, update_time = NOW()
            WHERE id = #{id} AND is_deleted = 0
              AND trade_status IN (10, 20)
              AND (sandbox_confirm_key IS NULL OR sandbox_confirm_key = #{idempotentKey})
            """)
    int claimSandboxConfirmation(@Param("id") Long id,
            @Param("idempotentKey") String idempotentKey);
}
