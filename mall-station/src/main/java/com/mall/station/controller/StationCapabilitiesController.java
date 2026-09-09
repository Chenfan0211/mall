package com.mall.station.controller;

import com.mall.api.station.dto.StationCapabilitiesDTO;
import com.mall.common.result.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/station/capabilities")
public class StationCapabilitiesController {

    private final StationCapabilitiesDTO capabilities;

    public StationCapabilitiesController(
            @Value("${mall.station.write.leave-enabled:false}") final boolean leaveEnabled,
            @Value("${mall.station.write.withdraw-enabled:false}") final boolean withdrawEnabled,
            @Value("${mall.station.write.exception-enabled:false}") final boolean exceptionEnabled,
            @Value("${mall.station.write.pickup-enabled:false}") final boolean pickupEnabled) {
        this.capabilities = new StationCapabilitiesDTO(
                leaveEnabled, withdrawEnabled, exceptionEnabled, pickupEnabled, false);
    }

    @GetMapping
    @PreAuthorize("@stationAuthorization.can('station:base:view')")
    public Result<StationCapabilitiesDTO> getCapabilities() {
        return Result.success(capabilities);
    }
}
