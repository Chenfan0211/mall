package com.mall.system.service;

import com.mall.common.event.EventEnvelope;

public interface OperationAuditService {

    void record(EventEnvelope event, String environmentMode);
}
