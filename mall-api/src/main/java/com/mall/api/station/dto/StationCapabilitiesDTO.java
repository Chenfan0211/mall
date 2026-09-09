package com.mall.api.station.dto;

public record StationCapabilitiesDTO(
        boolean leaveEnabled,
        boolean withdrawEnabled,
        boolean exceptionEnabled,
        boolean pickupEnabled,
        boolean arrivalConfirmEnabled) {
}
