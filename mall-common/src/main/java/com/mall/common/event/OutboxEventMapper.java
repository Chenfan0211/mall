package com.mall.common.event;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OutboxEventMapper extends BaseMapper<OutboxEvent> {

    @Select("SELECT * FROM evt_outbox WHERE status = 'PENDING' "
            + "AND (next_retry_at IS NULL OR next_retry_at <= #{now}) "
            + "ORDER BY id LIMIT #{limit}")
    List<OutboxEvent> selectPending(@Param("now") LocalDateTime now, @Param("limit") int limit);

    @Select("SELECT * FROM evt_outbox WHERE biz_key = #{bizKey} AND event_type = #{eventType} "
            + "AND event_version = #{version} LIMIT 1")
    OutboxEvent findByBizKey(@Param("bizKey") String bizKey, @Param("eventType") String eventType,
            @Param("version") Integer version);
}
