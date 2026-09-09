package com.mall.common.event;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface EventConsumeRecordMapper extends BaseMapper<EventConsumeRecord> {

    @Select("SELECT * FROM evt_consume_record WHERE consumer_group = #{group} "
            + "AND event_type = #{eventType} AND biz_key = #{bizKey} AND event_version = #{version} LIMIT 1")
    EventConsumeRecord find(@Param("group") String group, @Param("eventType") String eventType,
            @Param("bizKey") String bizKey, @Param("version") Integer version);

    @Update("UPDATE evt_consume_record SET status = 'PROCESSING', lease_owner = #{leaseOwner}, "
            + "lease_until = #{leaseUntil}, update_time = #{now} "
            + "WHERE consumer_group = #{group} AND event_type = #{eventType} "
            + "AND biz_key = #{bizKey} AND event_version = #{version} "
            + "AND (status = 'RETRY' OR (status = 'PROCESSING' "
            + "AND (lease_until IS NULL OR lease_until <= #{now})))")
    int claimAvailable(@Param("group") String group, @Param("eventType") String eventType,
            @Param("bizKey") String bizKey, @Param("version") Integer version,
            @Param("leaseOwner") String leaseOwner, @Param("leaseUntil") LocalDateTime leaseUntil,
            @Param("now") LocalDateTime now);

    @Update("UPDATE evt_consume_record SET status = 'SUCCESS', last_error = NULL, "
            + "lease_owner = NULL, lease_until = NULL, consumed_at = #{now}, update_time = #{now} "
            + "WHERE consumer_group = #{group} AND event_type = #{eventType} "
            + "AND biz_key = #{bizKey} AND event_version = #{version} "
            + "AND status = 'PROCESSING' AND lease_owner = #{leaseOwner}")
    int markClaimSuccess(@Param("group") String group, @Param("eventType") String eventType,
            @Param("bizKey") String bizKey, @Param("version") Integer version,
            @Param("leaseOwner") String leaseOwner, @Param("now") LocalDateTime now);

    @Update("UPDATE evt_consume_record SET "
            + "status = IF(retry_count + 1 >= 3, 'DEAD_LETTER', 'RETRY'), "
            + "retry_count = retry_count + 1, last_error = #{error}, "
            + "lease_owner = NULL, lease_until = NULL, update_time = #{now} "
            + "WHERE consumer_group = #{group} AND event_type = #{eventType} "
            + "AND biz_key = #{bizKey} AND event_version = #{version} "
            + "AND status = 'PROCESSING' AND lease_owner = #{leaseOwner}")
    int markClaimFailure(@Param("group") String group, @Param("eventType") String eventType,
            @Param("bizKey") String bizKey, @Param("version") Integer version,
            @Param("leaseOwner") String leaseOwner, @Param("error") String error,
            @Param("now") LocalDateTime now);

    @Update("UPDATE evt_consume_record SET status = 'PROCESSING', update_time = #{now} "
            + "WHERE id = #{id} AND status = 'DEAD_LETTER'")
    int claimDeadLetter(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Update("UPDATE evt_consume_record SET status = 'PROCESSING', lease_owner = #{leaseOwner}, "
            + "lease_until = #{leaseUntil}, update_time = #{now} WHERE id = #{id} "
            + "AND (status = 'DEAD_LETTER' OR (status = 'PROCESSING' "
            + "AND (lease_until IS NULL OR lease_until <= #{now})))")
    int claimRecovery(@Param("id") Long id, @Param("leaseOwner") String leaseOwner,
            @Param("leaseUntil") LocalDateTime leaseUntil, @Param("now") LocalDateTime now);

    @Update("UPDATE evt_consume_record SET status = 'SUCCESS', last_error = NULL, "
            + "lease_owner = NULL, lease_until = NULL, consumed_at = #{now}, update_time = #{now} "
            + "WHERE id = #{id} AND status = 'PROCESSING'")
    int markRecoverySuccess(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Update("UPDATE evt_consume_record SET status = 'SUCCESS', last_error = NULL, "
            + "lease_owner = NULL, lease_until = NULL, consumed_at = #{now}, update_time = #{now} "
            + "WHERE id = #{id} AND status = 'PROCESSING' AND lease_owner = #{leaseOwner}")
    int markRecoverySuccess(@Param("id") Long id, @Param("leaseOwner") String leaseOwner,
            @Param("now") LocalDateTime now);

    @Update("UPDATE evt_consume_record SET status = 'DEAD_LETTER', last_error = #{error}, "
            + "lease_owner = NULL, lease_until = NULL, update_time = #{now} "
            + "WHERE id = #{id} AND status = 'PROCESSING'")
    int restoreDeadLetter(@Param("id") Long id, @Param("error") String error,
            @Param("now") LocalDateTime now);

    @Update("UPDATE evt_consume_record SET status = 'DEAD_LETTER', last_error = #{error}, "
            + "lease_owner = NULL, lease_until = NULL, update_time = #{now} "
            + "WHERE id = #{id} AND status = 'PROCESSING' AND lease_owner = #{leaseOwner}")
    int restoreDeadLetter(@Param("id") Long id, @Param("leaseOwner") String leaseOwner,
            @Param("error") String error, @Param("now") LocalDateTime now);
}
