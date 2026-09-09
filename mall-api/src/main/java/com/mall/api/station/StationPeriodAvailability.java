package com.mall.api.station;

/** C 端交易链路使用的站点-团期权威归属快照。 */
public record StationPeriodAvailability(
        Long stationId,
        Long cityId,
        Long regionId,
        Long leaderId,
        Long periodId) {
}
