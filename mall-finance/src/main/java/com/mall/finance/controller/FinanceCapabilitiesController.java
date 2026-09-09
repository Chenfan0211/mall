package com.mall.finance.controller;

import com.mall.api.finance.dto.FinanceCapabilitiesDTO;
import com.mall.common.result.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/finance/capabilities")
public class FinanceCapabilitiesController {

    private final boolean payoutEnabled;

    public FinanceCapabilitiesController(
            @Value("${mall.finance.payout-enabled:false}") final boolean payoutEnabled) {
        this.payoutEnabled = payoutEnabled;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('finance:withdraw:view')")
    public Result<FinanceCapabilitiesDTO> getCapabilities() {
        return Result.success(new FinanceCapabilitiesDTO(payoutEnabled));
    }
}
