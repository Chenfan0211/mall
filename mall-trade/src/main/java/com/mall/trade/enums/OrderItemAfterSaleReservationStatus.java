package com.mall.trade.enums;

public enum OrderItemAfterSaleReservationStatus {
    TEMPORARY(10L),
    CONFIRMED(15L),
    CONSUMED(20L),
    RELEASED(30L),
    EXPIRED(40L);

    private final Long code;

    OrderItemAfterSaleReservationStatus(final Long code) {
        this.code = code;
    }

    public Long getCode() {
        return code;
    }
}
