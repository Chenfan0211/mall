package com.mall.station.service;

public interface StationFailureAuditService {

    void recordFailure(String authority, String bizType, String bizNo,
            String idempotentKey, int httpStatus);
}
