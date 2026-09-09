package com.mall.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.user.entity.AfsAfterSale;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AfsAfterSaleMapper extends BaseMapper<AfsAfterSale> {

    @Select("SELECT * FROM afs_after_sale WHERE user_id = #{userId} "
            + "AND idempotent_key = #{idempotentKey} AND is_deleted = 0 LIMIT 1")
    AfsAfterSale selectByUserIdAndIdempotentKey(@Param("userId") Long userId,
            @Param("idempotentKey") String idempotentKey);
}
