package com.mall.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.user.entity.OrdCart;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;

@Mapper
public interface OrdCartMapper extends BaseMapper<OrdCart> {

    @Insert("""
            INSERT INTO ord_cart (
              id, user_id, city_id, station_id, period_id, product_id, sku_id, qty,
              selected_flag, valid_status, create_time, update_time, is_deleted
            ) VALUES (
              #{id}, #{userId}, #{cityId}, #{stationId}, #{periodId}, #{productId}, #{skuId}, #{qty},
              #{selectedFlag}, #{validStatus}, #{createTime}, #{updateTime}, #{isDeleted}
            )
            ON DUPLICATE KEY UPDATE
              city_id = VALUES(city_id),
              product_id = VALUES(product_id),
              qty = qty + VALUES(qty),
              selected_flag = VALUES(selected_flag),
              valid_status = VALUES(valid_status),
              update_time = VALUES(update_time),
              is_deleted = 0
            """)
    int upsertIncrement(OrdCart cart);
}
