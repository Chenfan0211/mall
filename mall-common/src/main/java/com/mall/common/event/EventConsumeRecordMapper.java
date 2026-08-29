package com.mall.common.event;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface EventConsumeRecordMapper extends BaseMapper<EventConsumeRecord> {

    @Select("SELECT * FROM evt_consume_record WHERE consumer_group = #{group} "
            + "AND event_type = #{eventType} AND biz_key = #{bizKey} AND event_version = #{version} LIMIT 1")
    EventConsumeRecord find(@Param("group") String group, @Param("eventType") String eventType,
            @Param("bizKey") String bizKey, @Param("version") Integer version);
}
