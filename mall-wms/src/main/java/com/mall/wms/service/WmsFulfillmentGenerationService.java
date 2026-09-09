package com.mall.wms.service;

import java.time.LocalDate;
import java.util.List;

/** Creates WMS-owned fulfillment documents from an immutable cutoff snapshot. */
public interface WmsFulfillmentGenerationService {
    int generate(Command command, String idempotentKey);

    record Command(Long periodId, String periodNo, Long stockMode, Long warehouseId,
            LocalDate deliveryDate, Long requiredQty, List<OrderItem> orderItems) { }

    record OrderItem(Long orderId, Long orderItemId, Long stationId, Long skuId, Long requiredQty) { }
}
