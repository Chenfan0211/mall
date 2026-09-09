package com.mall.supplier.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.supplier.dto.PurchaseAuditLogDTO;
import com.mall.api.supplier.dto.PurchaseItemDTO;
import com.mall.api.supplier.dto.PurchaseOrderDTO;
import com.mall.api.supplier.dto.PurchaseSourceLogDTO;
import com.mall.api.supplier.vo.PurchaseItemQueryVO;
import com.mall.api.supplier.vo.PurchaseOrderQueryVO;
import com.mall.api.supplier.vo.PurchaseConfirmVO;
import com.mall.api.supplier.vo.PurchaseSupplementVO;
import com.mall.api.supplier.vo.DeliveryShortageVO;
import com.mall.api.supplier.dto.SupplierCommandResultDTO;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.security.DataScopeContext;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.supplier.convert.SupplierConvert;
import com.mall.supplier.entity.PurPurchaseAuditLog;
import com.mall.supplier.entity.PurPurchaseItem;
import com.mall.supplier.entity.PurPurchaseOrder;
import com.mall.supplier.entity.PurPurchaseSourceLog;
import com.mall.supplier.entity.PurPurchaseShortageRecord;
import com.mall.supplier.entity.PurPurchaseReplenishRecord;
import com.mall.supplier.entity.SupplierExceptionRecord;
import com.mall.supplier.mapper.PurPurchaseAuditLogMapper;
import com.mall.supplier.mapper.PurPurchaseItemMapper;
import com.mall.supplier.mapper.PurPurchaseOrderMapper;
import com.mall.supplier.mapper.PurPurchaseSourceLogMapper;
import com.mall.supplier.mapper.PurPurchaseShortageRecordMapper;
import com.mall.supplier.mapper.PurPurchaseReplenishRecordMapper;
import com.mall.supplier.mapper.SupplierExceptionRecordMapper;
import com.mall.supplier.service.PurchaseService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class PurchaseServiceImpl implements PurchaseService {

    private final PurPurchaseOrderMapper purchaseOrderMapper;
    private final PurPurchaseItemMapper purchaseItemMapper;
    private final PurPurchaseAuditLogMapper auditLogMapper;
    private final PurPurchaseSourceLogMapper sourceLogMapper;
    private final SupplierConvert supplierConvert;
    private final OutboxPublisher outboxPublisher;
    private final PurPurchaseShortageRecordMapper shortageRecordMapper;
    private final PurPurchaseReplenishRecordMapper replenishRecordMapper;
    private final SupplierExceptionRecordMapper exceptionRecordMapper;

    @Autowired
    public PurchaseServiceImpl(
            final PurPurchaseOrderMapper purchaseOrderMapper,
            final PurPurchaseItemMapper purchaseItemMapper,
            final PurPurchaseAuditLogMapper auditLogMapper,
            final PurPurchaseSourceLogMapper sourceLogMapper,
            final SupplierConvert supplierConvert,
            final OutboxPublisher outboxPublisher,
            final PurPurchaseShortageRecordMapper shortageRecordMapper,
            final PurPurchaseReplenishRecordMapper replenishRecordMapper,
            final SupplierExceptionRecordMapper exceptionRecordMapper) {
        this.purchaseOrderMapper = purchaseOrderMapper;
        this.purchaseItemMapper = purchaseItemMapper;
        this.auditLogMapper = auditLogMapper;
        this.sourceLogMapper = sourceLogMapper;
        this.supplierConvert = supplierConvert;
        this.outboxPublisher = outboxPublisher;
        this.shortageRecordMapper = shortageRecordMapper;
        this.replenishRecordMapper = replenishRecordMapper;
        this.exceptionRecordMapper = exceptionRecordMapper;
    }

    public PurchaseServiceImpl(final PurPurchaseOrderMapper purchaseOrderMapper,
            final PurPurchaseItemMapper purchaseItemMapper, final PurPurchaseAuditLogMapper auditLogMapper,
            final PurPurchaseSourceLogMapper sourceLogMapper, final SupplierConvert supplierConvert) {
        this(purchaseOrderMapper, purchaseItemMapper, auditLogMapper, sourceLogMapper, supplierConvert, null, null, null, null);
    }

    @Override
    public PageResult<PurchaseOrderDTO> pagePurchaseOrders(final PurchaseOrderQueryVO query) {
        final PurchaseOrderQueryVO safeQuery = query == null ? new PurchaseOrderQueryVO() : query;
        final LambdaQueryWrapper<PurPurchaseOrder> wrapper = new LambdaQueryWrapper<PurPurchaseOrder>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), PurPurchaseOrder::getPurchaseNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getSourceType() != null, PurPurchaseOrder::getSourceType, safeQuery.getSourceType())
                .eq(safeQuery.getSupplierId() != null, PurPurchaseOrder::getSupplierId, safeQuery.getSupplierId())
                .eq(safeQuery.getWarehouseId() != null, PurPurchaseOrder::getWarehouseId, safeQuery.getWarehouseId())
                .eq(safeQuery.getCityId() != null, PurPurchaseOrder::getCityId, safeQuery.getCityId())
                .eq(safeQuery.getPurchaseStatus() != null, PurPurchaseOrder::getPurchaseStatus,
                        safeQuery.getPurchaseStatus())
                .eq(safeQuery.getAuditStatus() != null, PurPurchaseOrder::getAuditStatus, safeQuery.getAuditStatus())
                .eq(safeQuery.getDeliveryDate() != null, PurPurchaseOrder::getDeliveryDate,
                        safeQuery.getDeliveryDate())
                .orderByDesc(PurPurchaseOrder::getId);
        final Page<PurPurchaseOrder> page = purchaseOrderMapper.selectPage(
                Page.of(safeQuery.getPageNum(), safeQuery.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream()
                .map(supplierConvert::toPurchaseOrderDTO)
                .toList());
    }

    @Override
    public PurchaseOrderDTO getPurchaseOrder(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "采购单ID不能为空");
        }
        final PurPurchaseOrder purchaseOrder = purchaseOrderMapper.selectById(id);
        if (purchaseOrder == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "采购单不存在");
        }
        return supplierConvert.toPurchaseOrderDTO(purchaseOrder);
    }

    @Override
    public PageResult<PurchaseItemDTO> pagePurchaseItems(final PurchaseItemQueryVO query) {
        final PurchaseItemQueryVO safeQuery = query == null ? new PurchaseItemQueryVO() : query;
        final LambdaQueryWrapper<PurPurchaseItem> wrapper = new LambdaQueryWrapper<PurPurchaseItem>()
                .eq(safeQuery.getPurchaseId() != null, PurPurchaseItem::getPurchaseId, safeQuery.getPurchaseId())
                .eq(StringUtils.hasText(safeQuery.getPurchaseNo()), PurPurchaseItem::getPurchaseNo,
                        safeQuery.getPurchaseNo())
                .eq(safeQuery.getProductId() != null, PurPurchaseItem::getProductId, safeQuery.getProductId())
                .eq(safeQuery.getSkuId() != null, PurPurchaseItem::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getSupplierId() != null, PurPurchaseItem::getSupplierId, safeQuery.getSupplierId())
                .eq(safeQuery.getWarehouseId() != null, PurPurchaseItem::getWarehouseId, safeQuery.getWarehouseId())
                .eq(safeQuery.getStatus() != null, PurPurchaseItem::getStatus, safeQuery.getStatus())
                .orderByDesc(PurPurchaseItem::getId);
        final Page<PurPurchaseItem> page = purchaseItemMapper.selectPage(
                Page.of(safeQuery.getPageNum(), safeQuery.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream()
                .map(supplierConvert::toPurchaseItemDTO)
                .toList());
    }

    @Override
    public PurchaseItemDTO getPurchaseItem(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "采购明细ID不能为空");
        }
        final PurPurchaseItem purchaseItem = purchaseItemMapper.selectById(id);
        if (purchaseItem == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "采购明细不存在");
        }
        return supplierConvert.toPurchaseItemDTO(purchaseItem);
    }

    @Override
    public List<PurchaseAuditLogDTO> listAuditLogs(final Long purchaseId) {
        if (purchaseId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "采购单ID不能为空");
        }
        final LambdaQueryWrapper<PurPurchaseAuditLog> wrapper = new LambdaQueryWrapper<PurPurchaseAuditLog>()
                .eq(PurPurchaseAuditLog::getPurchaseId, purchaseId)
                .orderByAsc(PurPurchaseAuditLog::getCreateTime)
                .orderByAsc(PurPurchaseAuditLog::getId);
        return auditLogMapper.selectList(wrapper).stream()
                .map(supplierConvert::toPurchaseAuditLogDTO)
                .toList();
    }

    @Override
    public List<PurchaseSourceLogDTO> listSourceLogs(final Long purchaseId) {
        if (purchaseId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "采购单ID不能为空");
        }
        final LambdaQueryWrapper<PurPurchaseSourceLog> wrapper = new LambdaQueryWrapper<PurPurchaseSourceLog>()
                .eq(PurPurchaseSourceLog::getPurchaseId, purchaseId)
                .orderByAsc(PurPurchaseSourceLog::getCreateTime)
                .orderByAsc(PurPurchaseSourceLog::getId);
        return sourceLogMapper.selectList(wrapper).stream()
                .map(supplierConvert::toPurchaseSourceLogDTO)
                .toList();
    }

    @Override
    @Transactional
    public SupplierCommandResultDTO confirmSupply(final PurchaseConfirmVO command) {
        require(command == null ? null : command.getPurchaseId(), "采购单ID不能为空");
        requireText(command.getIdempotentKey(), "幂等键不能为空");
        final PurPurchaseOrder order = loadScoped(command.getPurchaseId());
        final PurPurchaseAuditLog existing = auditLogMapper.selectOne(new LambdaQueryWrapper<PurPurchaseAuditLog>()
                .eq(PurPurchaseAuditLog::getPurchaseId, order.getId())
                .eq(PurPurchaseAuditLog::getIdempotentKey, command.getIdempotentKey()));
        if (existing != null) return result(order.getId(), order.getPurchaseNo(), order.getPurchaseStatus(), command.getIdempotentKey());
        if (!java.util.Objects.equals(order.getPurchaseStatus(), 10L)
                || (order.getAuditStatus() != null && !java.util.Objects.equals(order.getAuditStatus(), 10L)
                && !java.util.Objects.equals(order.getAuditStatus(), 20L))) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前采购单状态不可确认供货");
        }
        final Long before = order.getPurchaseStatus();
        order.setAuditStatus(20L); order.setPurchaseStatus(20L);
        purchaseOrderMapper.updateById(order);
        final PurPurchaseAuditLog log = new PurPurchaseAuditLog();
        log.setId(IdWorker.getId()); log.setPurchaseId(order.getId()); log.setAuditAction(1L);
        log.setBeforeStatus(before); log.setAfterStatus(20L); log.setAuditAccountId(currentAccountId());
        log.setAuditRemark(command.getRemark()); log.setIdempotentKey(command.getIdempotentKey());
        auditLogMapper.insert(log);
        publish("PURCHASE_CONFIRMED", order.getPurchaseNo(), command.getIdempotentKey(), order);
        return result(order.getId(), order.getPurchaseNo(), 20L, command.getIdempotentKey());
    }

    @Override
    @Transactional
    public SupplierCommandResultDTO supplementSupply(final PurchaseSupplementVO command) {
        if (command == null) throw new BusinessException(CommonErrorCode.PARAM_ERROR, "补充供货参数不能为空");
        require(command.getPurchaseId(), "原采购单ID不能为空");
        requireText(command.getIdempotentKey(), "幂等键不能为空");
        final PurPurchaseOrder parent = loadScoped(command.getPurchaseId());
        if (!java.util.Objects.equals(parent.getPurchaseStatus(), 20L)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "原采购单未确认供货，不能补充供货");
        }
        final String purchaseNo = "SUP-" + command.getIdempotentKey();
        final PurPurchaseOrder existing = purchaseOrderMapper.selectOne(new LambdaQueryWrapper<PurPurchaseOrder>()
                .eq(PurPurchaseOrder::getPurchaseNo, purchaseNo));
        if (existing != null) return result(existing.getId(), purchaseNo, existing.getPurchaseStatus(), command.getIdempotentKey());
        final PurPurchaseItem sourceItem = purchaseItemMapper.selectOne(new LambdaQueryWrapper<PurPurchaseItem>()
                .eq(PurPurchaseItem::getPurchaseId, parent.getId())
                .eq(PurPurchaseItem::getSkuId, command.getSkuId())
                .eq(PurPurchaseItem::getProductId, command.getProductId())
                .last("LIMIT 1"));
        if (sourceItem == null) throw new BusinessException(CommonErrorCode.NOT_FOUND, "原采购单中不存在该商品明细");
        final long shortageQty = shortageRecordMapper == null ? 0L : shortageRecordMapper.selectList(
                new LambdaQueryWrapper<PurPurchaseShortageRecord>()
                        .eq(PurPurchaseShortageRecord::getPurchaseItemId, sourceItem.getId()))
                .stream().mapToLong(r -> r.getShortageQty() == null ? 0L : r.getShortageQty()).sum();
        final long replenishedQty = replenishRecordMapper == null ? 0L : replenishRecordMapper.selectList(
                new LambdaQueryWrapper<PurPurchaseReplenishRecord>()
                        .eq(PurPurchaseReplenishRecord::getPurchaseItemId, sourceItem.getId()))
                .stream().mapToLong(r -> r.getReplenishQty() == null ? 0L : r.getReplenishQty()).sum();
        if (shortageQty <= 0L || command.getQuantity() == null || command.getQuantity() > shortageQty - replenishedQty) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "补充供货数量超过待补缺货数量");
        }
        final PurPurchaseOrder order = new PurPurchaseOrder();
        order.setId(IdWorker.getId()); order.setPurchaseNo(purchaseNo); order.setSourceType(5L);
        order.setSupplierId(parent.getSupplierId());
        order.setWarehouseId(parent.getWarehouseId());
        order.setCityId(parent.getCityId());
        order.setDeliveryDate(command.getDeliveryDate() == null
                ? (parent.getDeliveryDate() == null ? LocalDate.now() : parent.getDeliveryDate())
                : command.getDeliveryDate());
        order.setPurchaseStatus(10L); order.setAuditStatus(10L); order.setCreateAccountId(currentAccountId()); order.setCreateReason(command.getReason());
        purchaseOrderMapper.insert(order);
        final PurPurchaseItem item = new PurPurchaseItem();
        item.setId(IdWorker.getId()); item.setPurchaseId(order.getId()); item.setPurchaseNo(purchaseNo); item.setProductId(command.getProductId());
        item.setSkuId(command.getSkuId()); item.setSupplierId(order.getSupplierId()); item.setWarehouseId(order.getWarehouseId());
        item.setApplyQty(command.getQuantity()); item.setPurchaseQty(command.getQuantity()); item.setReceivedQty(0L); item.setRejectedQty(0L); item.setStatus(1L);
        item.setPurchasePrice(java.math.BigDecimal.ZERO); purchaseItemMapper.insert(item);
        final PurPurchaseSourceLog source = new PurPurchaseSourceLog(); source.setId(IdWorker.getId()); source.setPurchaseId(order.getId());
        source.setSourceType(5L); source.setSourceBizNo(command.getIdempotentKey()); source.setSourceReason(command.getReason()); sourceLogMapper.insert(source);
        if (replenishRecordMapper != null) {
            final PurPurchaseReplenishRecord replenish = new PurPurchaseReplenishRecord();
            replenish.setId(IdWorker.getId());
            replenish.setPurchaseId(order.getId());
            replenish.setPurchaseItemId(sourceItem.getId());
            replenish.setSupplierId(parent.getSupplierId());
            replenish.setReplenishQty(command.getQuantity());
            replenish.setReason(command.getReason());
            replenish.setIdempotentKey(command.getIdempotentKey());
            replenishRecordMapper.insert(replenish);
        }
        publish("PURCHASE_SUPPLEMENTED", purchaseNo, command.getIdempotentKey(), order);
        return result(order.getId(), purchaseNo, 10L, command.getIdempotentKey());
    }

    @Override
    @Transactional
    public SupplierCommandResultDTO submitShortage(final DeliveryShortageVO command) {
        if (command == null || command.getPurchaseItemId() == null) throw new BusinessException(CommonErrorCode.PARAM_ERROR, "采购明细ID不能为空");
        requireText(command.getIdempotentKey(), "幂等键不能为空");
        final PurPurchaseItem item = purchaseItemMapper.selectById(command.getPurchaseItemId());
        if (item == null) throw new BusinessException(CommonErrorCode.NOT_FOUND, "采购明细不存在");
        if (command.getPurchaseId() != null && !java.util.Objects.equals(command.getPurchaseId(), item.getPurchaseId())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "采购明细不属于当前采购单");
        }
        ensureScope(item.getSupplierId());
        final PurPurchaseAuditLog existing = auditLogMapper.selectOne(new LambdaQueryWrapper<PurPurchaseAuditLog>()
                .eq(PurPurchaseAuditLog::getPurchaseId, item.getPurchaseId())
                .eq(PurPurchaseAuditLog::getIdempotentKey, command.getIdempotentKey()));
        if (existing != null) {
            return result(item.getId(), "SHORTAGE-" + command.getIdempotentKey(), item.getStatus(), command.getIdempotentKey());
        }
        final long qty = command.getShortageQty() == null ? 0L : command.getShortageQty();
        final long planned = item.getPurchaseQty() == null ? 0L : item.getPurchaseQty();
        final long rejected = item.getRejectedQty() == null ? 0L : item.getRejectedQty();
        if (qty <= 0 || rejected + qty > planned) throw new BusinessException(CommonErrorCode.CONFLICT, "缺货数量不能超过采购数量");
        item.setRejectedQty(rejected + qty); item.setShortageQty((item.getShortageQty() == null ? 0L : item.getShortageQty()) + qty); purchaseItemMapper.updateById(item);
        if (shortageRecordMapper != null) {
            final PurPurchaseShortageRecord shortage = new PurPurchaseShortageRecord();
            shortage.setId(IdWorker.getId());
            shortage.setPurchaseId(item.getPurchaseId());
            shortage.setPurchaseItemId(item.getId());
            shortage.setSupplierId(item.getSupplierId());
            shortage.setShortageQty(qty);
            shortage.setReason(command.getReason());
            shortage.setIdempotentKey(command.getIdempotentKey());
            shortageRecordMapper.insert(shortage);
        }
        final PurPurchaseAuditLog log = new PurPurchaseAuditLog(); log.setId(IdWorker.getId()); log.setPurchaseId(item.getPurchaseId());
        log.setAuditAction(3L); log.setBeforeStatus(item.getStatus()); log.setAfterStatus(item.getStatus()); log.setAuditAccountId(currentAccountId());
        log.setAuditRemark(command.getReason()); log.setIdempotentKey(command.getIdempotentKey()); auditLogMapper.insert(log);
        if (exceptionRecordMapper != null) {
            final SupplierExceptionRecord exception = new SupplierExceptionRecord();
            exception.setId(IdWorker.getId());
            exception.setExceptionNo("SUP-SHORTAGE-" + command.getIdempotentKey());
            exception.setExceptionType(31L);
            exception.setPriority(2L);
            exception.setSourceModule("mall-supplier");
            exception.setSourceBizType("PURCHASE_SHORTAGE");
            exception.setSourceBizNo(item.getPurchaseNo());
            exception.setSupplierId(item.getSupplierId());
            exception.setWarehouseId(item.getWarehouseId());
            exception.setStatus(10L);
            exception.setTitle("供应商缺货反馈");
            exception.setDescription(command.getReason());
            exceptionRecordMapper.insert(exception);
        }
        publish("PURCHASE_SHORTAGE", item.getPurchaseNo(), command.getIdempotentKey(), command);
        return result(item.getId(), "SHORTAGE-" + command.getIdempotentKey(), 10L, command.getIdempotentKey());
    }

    private PurPurchaseOrder loadScoped(Long id) {
        final PurPurchaseOrder order = purchaseOrderMapper.selectById(id);
        if (order == null) throw new BusinessException(CommonErrorCode.NOT_FOUND, "采购单不存在");
        ensureScope(order.getSupplierId());
        return order;
    }

    private void ensureScope(Long supplierId) {
        final DataScopeContext.DataScope scope = DataScopeContext.get();
        if (supplierId == null || scope == null
                || (!scope.isAllPlatform() && !scope.getSupplierIds().contains(supplierId))) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "无权操作该供应商采购单");
        }
    }

    private Long resolveSupplierId() {
        final DataScopeContext.DataScope scope = DataScopeContext.get();
        if (scope != null && scope.getSupplierIds().size() == 1) return scope.getSupplierIds().iterator().next();
        throw new BusinessException(CommonErrorCode.FORBIDDEN, "当前账号未绑定供应商数据范围");
    }

    private Long currentAccountId() { return DataScopeContext.get() == null ? null : DataScopeContext.get().getAccountId(); }
    private void require(Long value, String message) { if (value == null) throw new BusinessException(CommonErrorCode.PARAM_ERROR, message); }
    private void requireText(String value, String message) { if (!StringUtils.hasText(value)) throw new BusinessException(CommonErrorCode.PARAM_ERROR, message); }
    private SupplierCommandResultDTO result(Long id, String no, Long status, String key) { final SupplierCommandResultDTO r = new SupplierCommandResultDTO(); r.setId(id); r.setResultNo(no); r.setStatus(status); r.setIdempotentKey(key); return r; }
    private void publish(String type, String bizKey, String key, Object payload) {
        if (outboxPublisher == null) {
            throw new IllegalStateException("供应商写操作必须配置 OutboxPublisher");
        }
        outboxPublisher.enqueue(new EventEnvelope(UUID.randomUUID().toString(), UUID.randomUUID().toString(), bizKey + ":" + key, type, 1, LocalDateTime.now(), payload));
    }
}
