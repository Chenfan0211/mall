package com.mall.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.finance.entity.FinSplitFlow;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface FinSplitFlowMapper extends BaseMapper<FinSplitFlow> {

    @Select("SELECT * FROM fin_split_flow WHERE split_status = 40 AND is_deleted = 0 "
            + "ORDER BY id LIMIT #{limit}")
    List<FinSplitFlow> selectFailedForRetry(@Param("limit") int limit);

    @Update("UPDATE fin_split_flow SET split_status = 20, retry_count = retry_count + 1, "
            + "last_retry_key = #{retryKey}, update_time = #{updateTime} "
            + "WHERE id = #{id} AND split_status = 40 AND is_deleted = 0")
    int claimFailedForRetry(@Param("id") Long id, @Param("retryKey") String retryKey,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE fin_split_flow SET split_status = 30, fail_reason = NULL, update_time = #{updateTime} "
            + "WHERE id = #{id} AND split_status = 20 AND is_deleted = 0")
    int markRetrySuccess(@Param("id") Long id, @Param("updateTime") LocalDateTime updateTime);
}
