package com.mall.station.dto;

import java.time.LocalDateTime;

public record LeaderApplicationDTO(Long id, String applyNo, Long userId, Long cityId, Long stationId,
                                   Long applyType, String contactName, String contactMobile, String storeName,
                                   String storeAddress, String applyReason, Long status, String rejectReason,
                                   LocalDateTime auditTime, LocalDateTime createTime) {
}
