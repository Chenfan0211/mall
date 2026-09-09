package com.mall.trade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.trade.entity.OrdOrderItem;
import java.time.LocalDateTime;
import java.util.List;
import com.mall.trade.service.OrderDeliveryBindingService;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Select;

public interface OrdOrderItemMapper extends BaseMapper<OrdOrderItem> {

    @Select("SELECT * FROM ord_order_item WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    OrdOrderItem selectByIdForUpdate(@Param("id") Long id);

    @Select("SELECT * FROM ord_order_item WHERE order_id = #{orderId} AND is_deleted = 0 ORDER BY id FOR UPDATE")
    List<OrdOrderItem> selectByOrderIdForUpdate(@Param("orderId") Long orderId);

    List<FulfillmentRequiredQuantity> sumFulfillableQuantityByPeriod(
            @Param("periodId") Long periodId, @Param("cutoffAt") LocalDateTime cutoffAt);

    List<FulfillmentOrderItem> listFulfillableOrderItemsByPeriod(
            @Param("periodId") Long periodId, @Param("cutoffAt") LocalDateTime cutoffAt);

    int bindDeliveryStations(@Param("bindings") List<OrderDeliveryBindingService.Binding> bindings,
            @Param("now") LocalDateTime now);

    @Update("""
            UPDATE ord_order_item
            SET after_sale_reserved_qty = after_sale_reserved_qty + #{qty},
                after_sale_status = 10,
                update_time = #{now}
            WHERE id = #{orderItemId}
              AND is_deleted = 0
              AND #{qty} <= qty - refunded_qty - after_sale_reserved_qty
            """)
    int reserveAfterSaleQty(@Param("orderItemId") Long orderItemId, @Param("qty") Long qty,
            @Param("now") LocalDateTime now);

    @Update("""
            UPDATE ord_order_item
            SET after_sale_reserved_qty = after_sale_reserved_qty - #{qty},
                after_sale_status = 40,
                refunded_qty = refunded_qty + #{qty},
                update_time = #{now}
            WHERE id = #{orderItemId}
              AND is_deleted = 0
              AND after_sale_reserved_qty >= #{qty}
              AND refunded_qty + #{qty} <= qty
            """)
    int consumeReservedQty(@Param("orderItemId") Long orderItemId, @Param("qty") Long qty,
            @Param("now") LocalDateTime now);

    @Update("""
            UPDATE ord_order_item
            SET after_sale_reserved_qty = after_sale_reserved_qty - #{qty},
                after_sale_status = CASE WHEN after_sale_reserved_qty <= #{qty} THEN 0 ELSE after_sale_status END,
                update_time = #{now}
            WHERE id = #{orderItemId} AND is_deleted = 0
              AND after_sale_reserved_qty >= #{qty}
            """)
    int releaseAfterSaleQty(@Param("orderItemId") Long orderItemId, @Param("qty") Long qty,
            @Param("now") LocalDateTime now);
}
