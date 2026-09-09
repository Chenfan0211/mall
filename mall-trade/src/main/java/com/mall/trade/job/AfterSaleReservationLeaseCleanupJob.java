package com.mall.trade.job;

import com.mall.trade.service.OrderItemService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AfterSaleReservationLeaseCleanupJob {

    private final OrderItemService orderItemService;

    public AfterSaleReservationLeaseCleanupJob(final OrderItemService orderItemService) {
        this.orderItemService = orderItemService;
    }

    @Scheduled(fixedDelayString = "${mall.trade.aftersale-reservation-cleanup-delay-ms:1000}")
    public void releaseOneExpiredReservation() {
        orderItemService.releaseOneExpiredAfterSaleReservation();
    }
}
