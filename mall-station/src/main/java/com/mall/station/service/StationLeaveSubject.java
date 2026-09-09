package com.mall.station.service;

/** 当前站点工作台主体可提交休假的唯一站点与团长归属。 */
public record StationLeaveSubject(Long stationId, Long leaderId) {
}
