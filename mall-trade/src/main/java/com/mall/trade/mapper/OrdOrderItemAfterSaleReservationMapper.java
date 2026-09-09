package com.mall.trade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.trade.entity.OrdOrderItemAfterSaleReservation;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface OrdOrderItemAfterSaleReservationMapper extends BaseMapper<OrdOrderItemAfterSaleReservation> {

    @Select("SELECT * FROM ord_order_item_aftersale_reservation WHERE after_sale_id = #{afterSaleId} "
            + "AND order_item_id = #{orderItemId} AND is_deleted = 0 FOR UPDATE")
    OrdOrderItemAfterSaleReservation selectByAfterSaleAndOrderItemForUpdate(
            @Param("afterSaleId") Long afterSaleId, @Param("orderItemId") Long orderItemId);

    @Select("SELECT * FROM ord_order_item_aftersale_reservation WHERE reservation_status = 10 "
            + "AND expires_at IS NOT NULL AND expires_at <= #{now} AND is_deleted = 0 "
            + "ORDER BY expires_at, id LIMIT 1 FOR UPDATE SKIP LOCKED")
    OrdOrderItemAfterSaleReservation selectOneExpiredForUpdate(@Param("now") LocalDateTime now);

    @Update("UPDATE ord_order_item_aftersale_reservation SET reservation_status = 15, expires_at = NULL, "
            + "update_time = #{now} WHERE id = #{id} AND is_deleted = 0 AND reservation_status = 10")
    int markConfirmed(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Update("UPDATE ord_order_item_aftersale_reservation SET reservation_status = 15, expires_at = NULL, "
            + "update_time = #{now} WHERE id = #{id} AND is_deleted = 0 AND reservation_status = 40")
    int markConfirmedFromExpired(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Update("UPDATE ord_order_item_aftersale_reservation SET reservation_status = 20, refund_no = #{refundNo}, "
            + "update_time = #{now} WHERE id = #{id} AND is_deleted = 0 AND reservation_status = 15")
    int markConsumed(@Param("id") Long id, @Param("refundNo") String refundNo,
            @Param("now") LocalDateTime now);

    @Update("UPDATE ord_order_item_aftersale_reservation SET reservation_status = 30, update_time = #{now} "
            + "WHERE id = #{id} AND is_deleted = 0 AND reservation_status IN (10, 15)")
    int markReleased(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Update("UPDATE ord_order_item_aftersale_reservation SET reservation_status = 30, update_time = #{now} "
            + "WHERE id = #{id} AND is_deleted = 0 AND reservation_status = 40")
    int markReleasedFromExpired(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Update("UPDATE ord_order_item_aftersale_reservation SET reservation_status = 40, update_time = #{now} "
            + "WHERE id = #{id} AND is_deleted = 0 AND reservation_status = 10 "
            + "AND expires_at = #{expiresAt} AND expires_at <= #{now}")
    int markExpired(@Param("id") Long id, @Param("expiresAt") LocalDateTime expiresAt,
            @Param("now") LocalDateTime now);
}
