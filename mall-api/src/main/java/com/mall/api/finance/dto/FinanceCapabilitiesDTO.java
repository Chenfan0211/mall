package com.mall.api.finance.dto;

public class FinanceCapabilitiesDTO {

    private boolean payoutEnabled;

    public FinanceCapabilitiesDTO() {
    }

    public FinanceCapabilitiesDTO(final boolean payoutEnabled) {
        this.payoutEnabled = payoutEnabled;
    }

    public boolean isPayoutEnabled() {
        return payoutEnabled;
    }

    public void setPayoutEnabled(final boolean payoutEnabled) {
        this.payoutEnabled = payoutEnabled;
    }
}
