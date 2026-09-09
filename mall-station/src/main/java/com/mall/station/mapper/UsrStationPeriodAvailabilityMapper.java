package com.mall.station.mapper;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UsrStationPeriodAvailabilityMapper {

    default int upsertUnavailable(final Long stationId, final Long periodId, final Long sourceLeaveId,
            final String reason, final LocalDateTime now) {
        return doUpsertUnavailable(IdWorker.getId(), stationId, periodId, sourceLeaveId, reason, now);
    }

    @Insert("""
            INSERT INTO usr_station_period_availability
                (id, station_id, period_id, availability_status, source_leave_id, reason,
                 create_time, update_time, is_deleted)
            VALUES
                (#{id}, #{stationId}, #{periodId}, 2, #{sourceLeaveId}, #{reason},
                 #{now}, #{now}, 0)
            ON DUPLICATE KEY UPDATE
                availability_status = 2,
                source_leave_id = VALUES(source_leave_id),
                reason = VALUES(reason),
                update_time = VALUES(update_time),
                is_deleted = 0
            """)
    int doUpsertUnavailable(@Param("id") Long id,
            @Param("stationId") Long stationId,
            @Param("periodId") Long periodId,
            @Param("sourceLeaveId") Long sourceLeaveId,
            @Param("reason") String reason,
            @Param("now") LocalDateTime now);
}
