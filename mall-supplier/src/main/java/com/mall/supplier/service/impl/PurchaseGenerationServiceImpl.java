package com.mall.supplier.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.supplier.entity.PurPurchaseItem;
import com.mall.supplier.entity.PurPurchaseOrder;
import com.mall.supplier.entity.PurPurchaseSourceLog;
import com.mall.supplier.mapper.PurPurchaseItemMapper;
import com.mall.supplier.mapper.PurPurchaseOrderMapper;
import com.mall.supplier.mapper.PurPurchaseSourceLogMapper;
import com.mall.supplier.service.PurchaseGenerationService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class PurchaseGenerationServiceImpl implements PurchaseGenerationService {

    private final PurPurchaseOrderMapper purchaseOrderMapper;
    private final PurPurchaseItemMapper purchaseItemMapper;
    private final PurPurchaseSourceLogMapper sourceLogMapper;

    public PurchaseGenerationServiceImpl(final PurPurchaseOrderMapper purchaseOrderMapper,
            final PurPurchaseItemMapper purchaseItemMapper,
            final PurPurchaseSourceLogMapper sourceLogMapper) {
        this.purchaseOrderMapper = purchaseOrderMapper;
        this.purchaseItemMapper = purchaseItemMapper;
        this.sourceLogMapper = sourceLogMapper;
    }

    @Override
    @Transactional
    public int generate(final Command command, final String idempotentKey) {
        if (command == null || !StringUtils.hasText(command.periodNo())
                || command.periodId() == null || command.warehouseId() == null
                || command.cityId() == null || command.deliveryDate() == null
                || !StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "截团采购快照参数不完整");
        }
        if (!Long.valueOf(2L).equals(command.stockMode())) {
            return 0;
        }
        final Map<Long, List<Item>> bySupplier = (command.items() == null ? List.<Item>of() : command.items())
                .stream()
                .filter(item -> item.supplierId() != null && requestedQty(item) > 0L)
                .collect(Collectors.groupingBy(Item::supplierId, LinkedHashMap::new, Collectors.toList()));
        int created = 0;
        for (final Map.Entry<Long, List<Item>> entry : bySupplier.entrySet()) {
            final Long supplierId = entry.getKey();
            final String purchaseNo = "PUR_SYS_" + command.periodNo() + "_" + supplierId;
            final PurPurchaseOrder existing = purchaseOrderMapper.selectOne(
                    new LambdaQueryWrapper<PurPurchaseOrder>()
                            .eq(PurPurchaseOrder::getPurchaseNo, purchaseNo));
            if (existing != null) {
                continue;
            }
            final LocalDateTime now = LocalDateTime.now();
            final PurPurchaseOrder order = new PurPurchaseOrder();
            order.setId(IdWorker.getId());
            order.setPurchaseNo(purchaseNo);
            order.setSourceType(1L);
            order.setPeriodId(command.periodId());
            order.setSupplierId(supplierId);
            order.setWarehouseId(command.warehouseId());
            order.setRegionId(command.regionId());
            order.setCityId(command.cityId());
            order.setDeliveryDate(command.deliveryDate());
            order.setPurchaseStatus(10L);
            order.setAuditStatus(20L);
            order.setCreateReason("系统截团自动生成采购单");
            order.setExpectedArrivalTime(command.deliveryDate().atTime(8, 0));
            order.setCreateTime(now);
            order.setUpdateTime(now);
            order.setDeleted(0L);
            try {
                purchaseOrderMapper.insert(order);
            } catch (DuplicateKeyException ignored) {
                continue;
            }
            for (final Item source : entry.getValue()) {
                final long qty = requestedQty(source);
                final PurPurchaseItem item = new PurPurchaseItem();
                item.setId(IdWorker.getId());
                item.setPurchaseId(order.getId());
                item.setPurchaseNo(order.getPurchaseNo());
                item.setProductId(source.productId());
                item.setSkuId(source.skuId());
                item.setSupplierId(supplierId);
                item.setWarehouseId(command.warehouseId());
                item.setApplyQty(qty);
                item.setPurchaseQty(qty);
                item.setReceivedQty(0L);
                item.setRejectedQty(0L);
                item.setShortageQty(0L);
                item.setPurchasePrice(source.purchasePrice() == null ? BigDecimal.ZERO : source.purchasePrice());
                item.setStatus(1L);
                item.setCreateTime(now);
                item.setUpdateTime(now);
                item.setDeleted(0L);
                purchaseItemMapper.insert(item);
            }
            final PurPurchaseSourceLog sourceLog = new PurPurchaseSourceLog();
            sourceLog.setId(IdWorker.getId());
            sourceLog.setPurchaseId(order.getId());
            sourceLog.setSourceType(1L);
            sourceLog.setSourceBizNo(command.periodNo());
            sourceLog.setSourceReason("截团快照事件:" + idempotentKey);
            sourceLog.setCreateTime(now);
            sourceLog.setUpdateTime(now);
            sourceLog.setDeleted(0L);
            sourceLogMapper.insert(sourceLog);
            created++;
        }
        return created;
    }

    private static long requestedQty(final Item item) {
        return Math.max(0L, item.requiredQty() == null ? 0L : item.requiredQty());
    }
}
