package com.mall.supplier.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Generates supplier-owned purchase documents from an immutable cutoff snapshot. */
public interface PurchaseGenerationService {

    int generate(Command command, String idempotentKey);

    record Command(Long periodId, String periodNo, Long stockMode, Long warehouseId,
            Long regionId, Long cityId, LocalDate deliveryDate, List<Item> items) { }

    record Item(Long periodSkuId, Long productId, Long skuId, Long supplierId,
            BigDecimal purchasePrice, Long requiredQty) { }
}
