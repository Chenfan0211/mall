package com.mall.api.station;

/** 只读契约：确认站点在指定团期可售，并返回服务端派生的归属。 */
public interface StationPeriodAvailabilityReader {

    StationPeriodAvailability requireAvailable(Long stationId, Long periodId);
}
