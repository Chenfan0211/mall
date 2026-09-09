package com.mall.common.event;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface OutboxEventMapper extends BaseMapper<OutboxEvent> {

    @Select("SELECT * FROM evt_outbox WHERE producer_service = #{producerService} AND ("
            + "(status = 'PENDING' AND (next_retry_at IS NULL OR next_retry_at <= #{now})) "
            + "OR (status = 'PROCESSING' AND lease_until <= #{now})) "
            + "ORDER BY id LIMIT #{limit}")
    List<OutboxEvent> selectClaimable(@Param("producerService") String producerService,
            @Param("now") LocalDateTime now, @Param("limit") int limit);

    @Update("UPDATE evt_outbox SET status = 'PROCESSING', lease_owner = #{owner}, "
            + "lease_until = #{leaseUntil}, update_time = #{now} WHERE id = #{id} "
            + "AND producer_service = #{producerService} AND "
            + "((status = 'PENDING' AND (next_retry_at IS NULL OR next_retry_at <= #{now})) "
            + "OR (status = 'PROCESSING' AND lease_until <= #{now}))")
    int claim(@Param("producerService") String producerService, @Param("id") Long id, @Param("owner") String owner,
            @Param("leaseUntil") LocalDateTime leaseUntil, @Param("now") LocalDateTime now);

    @Update("UPDATE evt_outbox SET status = 'PUBLISHED', published_at = #{publishedAt}, "
            + "last_error = NULL, lease_owner = NULL, lease_until = NULL, update_time = #{publishedAt} "
            + "WHERE id = #{id} AND producer_service = #{producerService} "
            + "AND status = 'PROCESSING' AND lease_owner = #{owner}")
    int markPublished(@Param("producerService") String producerService, @Param("id") Long id, @Param("owner") String owner,
            @Param("publishedAt") LocalDateTime publishedAt);

    @Update("UPDATE evt_outbox SET status = 'PENDING', retry_count = #{retryCount}, "
            + "next_retry_at = #{nextRetryAt}, last_error = #{error}, lease_owner = NULL, lease_until = NULL, "
            + "update_time = #{now} WHERE id = #{id} AND producer_service = #{producerService} "
            + "AND status = 'PROCESSING' AND lease_owner = #{owner}")
    int reschedule(@Param("producerService") String producerService, @Param("id") Long id, @Param("owner") String owner,
            @Param("retryCount") int retryCount, @Param("nextRetryAt") LocalDateTime nextRetryAt,
            @Param("error") String error, @Param("now") LocalDateTime now);

    @Update("UPDATE evt_outbox SET status = 'DEAD_LETTER', retry_count = #{retryCount}, "
            + "next_retry_at = NULL, last_error = #{error}, lease_owner = NULL, lease_until = NULL, "
            + "update_time = #{now} WHERE id = #{id} AND producer_service = #{producerService} "
            + "AND status = 'PROCESSING' AND lease_owner = #{owner}")
    int markDeadLetter(@Param("producerService") String producerService, @Param("id") Long id, @Param("owner") String owner,
            @Param("retryCount") int retryCount, @Param("error") String error,
            @Param("now") LocalDateTime now);

    @Update("UPDATE evt_outbox SET status = 'PENDING', retry_count = 0, next_retry_at = #{now}, "
            + "last_error = NULL, lease_owner = NULL, lease_until = NULL, update_time = #{now} "
            + "WHERE id = #{id} AND producer_service = #{producerService} AND status = 'DEAD_LETTER'")
    int recoverDeadLetter(@Param("producerService") String producerService,
            @Param("id") Long id, @Param("now") LocalDateTime now);

    @Select("SELECT COUNT(*) FROM evt_outbox WHERE producer_service = #{producerService} AND status = 'PENDING'")
    long countPending(@Param("producerService") String producerService);

    @Select("SELECT * FROM evt_outbox WHERE producer_service = #{producerService} "
            + "AND biz_key = #{bizKey} AND event_type = #{eventType} "
            + "AND event_version = #{version} LIMIT 1")
    OutboxEvent findByBizKey(@Param("producerService") String producerService,
            @Param("bizKey") String bizKey, @Param("eventType") String eventType,
            @Param("version") Integer version);

    @Select("SELECT * FROM evt_outbox WHERE id = #{id} AND producer_service = #{producerService}")
    OutboxEvent selectByIdAndProducerService(@Param("producerService") String producerService,
            @Param("id") Long id);
}
