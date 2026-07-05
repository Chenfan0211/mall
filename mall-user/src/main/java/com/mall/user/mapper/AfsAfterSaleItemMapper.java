package com.mall.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.api.aftersale.dto.AfterSaleItemDTO;
import com.mall.user.entity.AfsAfterSaleItem;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AfsAfterSaleItemMapper extends BaseMapper<AfsAfterSaleItem> {

    @Select("""
            SELECT
              ai.id,
              ai.after_sale_id AS afterSaleId,
              ai.order_item_id AS orderItemId,
              ai.sku_id AS skuId,
              ai.supplier_id AS supplierId,
              oi.product_name AS productName,
              oi.sku_name AS skuName,
              p.main_image_url AS mainImageUrl,
              ai.apply_qty AS applyQty,
              ai.approved_qty AS approvedQty,
              ai.refund_amount AS refundAmount,
              ai.create_time AS createTime
            FROM afs_after_sale_item ai
            LEFT JOIN ord_order_item oi ON oi.id = ai.order_item_id AND oi.is_deleted = 0
            LEFT JOIN prd_product p ON p.id = oi.product_id AND p.is_deleted = 0
            WHERE ai.is_deleted = 0
              AND ai.after_sale_id = #{afterSaleId}
            ORDER BY ai.id DESC
            """)
    List<AfterSaleItemDTO> listAfterSaleItems(@Param("afterSaleId") Long afterSaleId);
}
