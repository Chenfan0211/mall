package com.mall.supplier.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.supplier.dto.DeliveryItemDTO;
import com.mall.api.supplier.dto.DeliveryOrderDTO;
import com.mall.api.supplier.vo.DeliveryItemQueryVO;
import com.mall.api.supplier.vo.DeliveryOrderQueryVO;
import com.mall.api.supplier.vo.DeliveryCreateVO;
import com.mall.api.supplier.vo.DeliveryArrivalProofVO;
import com.mall.api.supplier.vo.DeliveryShortageVO;
import com.mall.api.supplier.vo.DeliveryInboundResultVO;
import com.mall.api.supplier.dto.SupplierCommandResultDTO;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.security.DataScopeContext;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.supplier.convert.SupplierConvert;
import com.mall.supplier.entity.PurDeliveryItem;
import com.mall.supplier.entity.PurDeliveryOrder;
import com.mall.supplier.entity.PurPurchaseItem;
import com.mall.supplier.entity.PurPurchaseOrder;
import com.mall.supplier.mapper.PurDeliveryItemMapper;
import com.mall.supplier.mapper.PurDeliveryOrderMapper;
import com.mall.supplier.mapper.PurPurchaseItemMapper;
import com.mall.supplier.mapper.PurPurchaseOrderMapper;
import com.mall.supplier.mapper.PurPurchaseAuditLogMapper;
import com.mall.supplier.entity.PurPurchaseAuditLog;
import com.mall.supplier.service.DeliveryService;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class DeliveryServiceImpl implements DeliveryService {

    private final PurDeliveryOrderMapper deliveryOrderMapper;
    private final PurDeliveryItemMapper deliveryItemMapper;
    private final SupplierConvert supplierConvert;
    private final PurPurchaseOrderMapper purchaseOrderMapper;
    private final PurPurchaseItemMapper purchaseItemMapper;
    private final OutboxPublisher outboxPublisher;
    private final PurPurchaseAuditLogMapper auditLogMapper;

    @Autowired
    public DeliveryServiceImpl(
            final PurDeliveryOrderMapper deliveryOrderMapper,
            final PurDeliveryItemMapper deliveryItemMapper,
            final SupplierConvert supplierConvert,
            final PurPurchaseOrderMapper purchaseOrderMapper,
            final PurPurchaseItemMapper purchaseItemMapper,
            final OutboxPublisher outboxPublisher,
            final PurPurchaseAuditLogMapper auditLogMapper) {
        this.deliveryOrderMapper = deliveryOrderMapper;
        this.deliveryItemMapper = deliveryItemMapper;
        this.supplierConvert = supplierConvert;
        this.purchaseOrderMapper = purchaseOrderMapper;
        this.purchaseItemMapper = purchaseItemMapper;
        this.outboxPublisher = outboxPublisher;
        this.auditLogMapper = auditLogMapper;
    }

    public DeliveryServiceImpl(final PurDeliveryOrderMapper deliveryOrderMapper,
            final PurDeliveryItemMapper deliveryItemMapper, final SupplierConvert supplierConvert) {
        this(deliveryOrderMapper, deliveryItemMapper, supplierConvert, null, null, null, null);
    }

    @Override
    public PageResult<DeliveryOrderDTO> pageDeliveryOrders(final DeliveryOrderQueryVO query) {
        final DeliveryOrderQueryVO safeQuery = query == null ? new DeliveryOrderQueryVO() : query;
        final LambdaQueryWrapper<PurDeliveryOrder> wrapper = new LambdaQueryWrapper<PurDeliveryOrder>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(PurDeliveryOrder::getDeliveryNo, safeQuery.getKeyword())
                        .or()
                        .like(PurDeliveryOrder::getPurchaseNo, safeQuery.getKeyword())
                        .or()
                        .like(PurDeliveryOrder::getVehicleNo, safeQuery.getKeyword()))
                .eq(safeQuery.getPurchaseId() != null, PurDeliveryOrder::getPurchaseId, safeQuery.getPurchaseId())
                .eq(StringUtils.hasText(safeQuery.getPurchaseNo()), PurDeliveryOrder::getPurchaseNo,
                        safeQuery.getPurchaseNo())
                .eq(safeQuery.getSupplierId() != null, PurDeliveryOrder::getSupplierId, safeQuery.getSupplierId())
                .eq(safeQuery.getWarehouseId() != null, PurDeliveryOrder::getWarehouseId, safeQuery.getWarehouseId())
                .eq(safeQuery.getStatus() != null, PurDeliveryOrder::getStatus, safeQuery.getStatus())
                .orderByDesc(PurDeliveryOrder::getId);
        final Page<PurDeliveryOrder> page = deliveryOrderMapper.selectPage(
                Page.of(safeQuery.getPageNum(), safeQuery.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream()
                .map(supplierConvert::toDeliveryOrderDTO)
                .toList());
    }

    @Override
    public DeliveryOrderDTO getDeliveryOrder(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "送货单ID不能为空");
        }
        final PurDeliveryOrder deliveryOrder = deliveryOrderMapper.selectById(id);
        if (deliveryOrder == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "送货单不存在");
        }
        return supplierConvert.toDeliveryOrderDTO(deliveryOrder);
    }

    @Override
    public PageResult<DeliveryItemDTO> pageDeliveryItems(final DeliveryItemQueryVO query) {
        final DeliveryItemQueryVO safeQuery = query == null ? new DeliveryItemQueryVO() : query;
        final LambdaQueryWrapper<PurDeliveryItem> wrapper = new LambdaQueryWrapper<PurDeliveryItem>()
                .eq(safeQuery.getDeliveryId() != null, PurDeliveryItem::getDeliveryId, safeQuery.getDeliveryId())
                .eq(safeQuery.getPurchaseItemId() != null, PurDeliveryItem::getPurchaseItemId,
                        safeQuery.getPurchaseItemId())
                .eq(safeQuery.getSkuId() != null, PurDeliveryItem::getSkuId, safeQuery.getSkuId())
                .orderByDesc(PurDeliveryItem::getId);
        final Page<PurDeliveryItem> page = deliveryItemMapper.selectPage(
                Page.of(safeQuery.getPageNum(), safeQuery.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream()
                .map(supplierConvert::toDeliveryItemDTO)
                .toList());
    }

    @Override
    public DeliveryItemDTO getDeliveryItem(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "送货明细ID不能为空");
        }
        final PurDeliveryItem deliveryItem = deliveryItemMapper.selectById(id);
        if (deliveryItem == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "送货明细不存在");
        }
        return supplierConvert.toDeliveryItemDTO(deliveryItem);
    }

    @Override
    public java.util.List<DeliveryItemDTO> listDeliveryItems(final Long deliveryId) {
        if (deliveryId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "送货单ID不能为空");
        }
        return deliveryItemMapper.selectList(new LambdaQueryWrapper<PurDeliveryItem>()
                        .eq(PurDeliveryItem::getDeliveryId, deliveryId)
                        .eq(PurDeliveryItem::getDeleted, 0L))
                .stream().map(supplierConvert::toDeliveryItemDTO).toList();
    }

    @Override
    @Transactional
    public SupplierCommandResultDTO createDelivery(final DeliveryCreateVO command) {
        if (command == null || command.getPurchaseId() == null) throw new BusinessException(CommonErrorCode.PARAM_ERROR, "采购单ID不能为空");
        require(command.getIdempotentKey(), "幂等键不能为空");
        final PurPurchaseOrder purchase = purchaseOrderMapper.selectById(command.getPurchaseId());
        if (purchase == null) throw new BusinessException(CommonErrorCode.NOT_FOUND, "采购单不存在");
        ensureScope(purchase.getSupplierId());
        if (!java.util.Objects.equals(purchase.getAuditStatus(), 20L)
                && !java.util.Objects.equals(purchase.getPurchaseStatus(), 20L)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "采购单未确认供货，不能创建送货单");
        }
        final String no = "DEL-" + command.getIdempotentKey();
        final PurDeliveryOrder old = deliveryOrderMapper.selectOne(new LambdaQueryWrapper<PurDeliveryOrder>().eq(PurDeliveryOrder::getIdempotentKey, command.getIdempotentKey()));
        if (old != null) return result(old.getId(), old.getDeliveryNo(), old.getStatus(), command.getIdempotentKey());
        final PurDeliveryOrder delivery = new PurDeliveryOrder(); delivery.setId(IdWorker.getId()); delivery.setDeliveryNo(no);
        delivery.setPurchaseId(purchase.getId()); delivery.setPurchaseNo(purchase.getPurchaseNo()); delivery.setSupplierId(purchase.getSupplierId());
        delivery.setWarehouseId(purchase.getWarehouseId()); delivery.setExpectedArrivalTime(command.getExpectedArrivalTime()); delivery.setContactName(command.getContactName());
        delivery.setContactMobile(command.getContactMobile()); delivery.setVehicleNo(command.getVehicleNo()); delivery.setArrivalProofJson(command.getArrivalProofJson());
        delivery.setStatus(10L); delivery.setIdempotentKey(command.getIdempotentKey()); deliveryOrderMapper.insert(delivery);
        final Map<Long, Long> requestedByPurchaseItem = new HashMap<>();
        final Set<Long> requestedSkus = new HashSet<>();
        if (command.getItems() != null) {
            for (final com.mall.api.supplier.dto.DeliveryItemDTO source : command.getItems()) {
                if (source == null || source.getPurchaseItemId() == null || source.getDeliveryQty() == null || source.getDeliveryQty() <= 0) {
                    throw new BusinessException(CommonErrorCode.PARAM_ERROR, "送货明细数量必须大于0");
                }
                if (source.getSkuId() == null || !requestedSkus.add(source.getSkuId())) {
                    throw new BusinessException(CommonErrorCode.CONFLICT, "同一送货单不能重复提交相同 SKU");
                }
                // Serialize delivery creation for a purchase line so concurrent
                // submissions cannot both pass the cumulative quantity check.
                final PurPurchaseItem purchaseItem = purchaseItemMapper.selectByIdForUpdate(source.getPurchaseItemId());
                if (purchaseItem == null || !java.util.Objects.equals(source.getSkuId(), purchaseItem.getSkuId())
                        || !java.util.Objects.equals(purchaseItem.getPurchaseId(), purchase.getId())
                        || !java.util.Objects.equals(purchaseItem.getSupplierId(), purchase.getSupplierId())) {
                    throw new BusinessException(CommonErrorCode.FORBIDDEN, "送货明细不属于当前采购单");
                }
                final long confirmedQty = purchaseItem.getPurchaseQty() == null ? 0L : purchaseItem.getPurchaseQty();
                final long previouslyCommitted = deliveryItemMapper.selectList(new LambdaQueryWrapper<PurDeliveryItem>()
                        .eq(PurDeliveryItem::getPurchaseItemId, source.getPurchaseItemId())
                        .eq(PurDeliveryItem::getDeleted, 0L)).stream()
                        .map(PurDeliveryItem::getDeliveryQty)
                        .filter(java.util.Objects::nonNull)
                        .mapToLong(Long::longValue)
                        .sum();
                final long currentRequest = requestedByPurchaseItem.merge(source.getPurchaseItemId(),
                        source.getDeliveryQty(), Long::sum);
                if (previouslyCommitted + currentRequest > confirmedQty) {
                    throw new BusinessException(CommonErrorCode.CONFLICT, "累计送货数量不能超过采购确认数量");
                }
                final PurDeliveryItem item = new PurDeliveryItem(); item.setId(IdWorker.getId()); item.setDeliveryId(delivery.getId());
                item.setPurchaseItemId(source.getPurchaseItemId()); item.setSkuId(source.getSkuId()); item.setDeliveryQty(source.getDeliveryQty());
                item.setReceivedQty(0L); item.setDiffQty(0L); deliveryItemMapper.insert(item);
            }
        }
        publish("DELIVERY_CREATED", no, command.getIdempotentKey(), delivery);
        return result(delivery.getId(), no, 10L, command.getIdempotentKey());
    }

    @Override
    @Transactional
    public SupplierCommandResultDTO submitArrivalProof(final DeliveryArrivalProofVO command) {
        if (command == null || command.getDeliveryId() == null) throw new BusinessException(CommonErrorCode.PARAM_ERROR, "送货单ID不能为空");
        require(command.getIdempotentKey(), "幂等键不能为空");
        if (command.getArrivalTime() == null) throw new BusinessException(CommonErrorCode.PARAM_ERROR, "到仓时间不能为空");
        require(command.getProofJson(), "到仓凭证不能为空");
        final PurDeliveryOrder delivery = deliveryOrderMapper.selectById(command.getDeliveryId());
        if (delivery == null) throw new BusinessException(CommonErrorCode.NOT_FOUND, "送货单不存在");
        ensureScope(delivery.getSupplierId());
        if (java.util.Objects.equals(delivery.getIdempotentKey(), command.getIdempotentKey()) && delivery.getArrivalProofJson() != null) return result(delivery.getId(), delivery.getDeliveryNo(), delivery.getStatus(), command.getIdempotentKey());
        if (!java.util.Objects.equals(delivery.getStatus(), 10L) && !java.util.Objects.equals(delivery.getStatus(), 20L)) throw new BusinessException(CommonErrorCode.CONFLICT, "当前送货单不可提交到仓凭证");
        if (java.util.Objects.equals(delivery.getStatus(), 20L)
                && !java.util.Objects.equals(delivery.getIdempotentKey(), command.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "送货单已提交到仓凭证，不允许覆盖");
        }
        delivery.setExpectedArrivalTime(command.getArrivalTime()); delivery.setArrivalProofJson(command.getProofJson()); delivery.setIdempotentKey(command.getIdempotentKey()); delivery.setStatus(20L); deliveryOrderMapper.updateById(delivery);
        publish("DELIVERY_ARRIVAL_PROOF", delivery.getDeliveryNo(), command.getIdempotentKey(), delivery);
        return result(delivery.getId(), delivery.getDeliveryNo(), 20L, command.getIdempotentKey());
    }

    @Override
    @Transactional
    public SupplierCommandResultDTO submitShortage(final DeliveryShortageVO command) {
        if (command == null || command.getPurchaseItemId() == null) throw new BusinessException(CommonErrorCode.PARAM_ERROR, "采购明细ID不能为空");
        require(command.getIdempotentKey(), "幂等键不能为空");
        final PurPurchaseItem item = purchaseItemMapper.selectById(command.getPurchaseItemId());
        if (item == null) throw new BusinessException(CommonErrorCode.NOT_FOUND, "采购明细不存在");
        if (command.getPurchaseId() != null && !java.util.Objects.equals(command.getPurchaseId(), item.getPurchaseId())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "采购明细不属于当前采购单");
        }
        ensureScope(item.getSupplierId());
        if (auditLogMapper != null) {
            final PurPurchaseAuditLog existing = auditLogMapper.selectOne(new LambdaQueryWrapper<PurPurchaseAuditLog>()
                    .eq(PurPurchaseAuditLog::getPurchaseId, item.getPurchaseId())
                    .eq(PurPurchaseAuditLog::getIdempotentKey, command.getIdempotentKey()));
            if (existing != null) {
                return result(item.getId(), "SHORTAGE-" + command.getIdempotentKey(), item.getStatus(), command.getIdempotentKey());
            }
        }
        final long requested = command.getShortageQty() == null ? 0L : command.getShortageQty();
        final long planned = item.getPurchaseQty() == null ? 0L : item.getPurchaseQty();
        final long old = item.getRejectedQty() == null ? 0L : item.getRejectedQty();
        if (requested <= 0 || requested + old > planned) throw new BusinessException(CommonErrorCode.CONFLICT, "缺货数量不能超过采购数量");
        item.setRejectedQty(old + requested); item.setShortageQty((item.getShortageQty() == null ? 0L : item.getShortageQty()) + requested); purchaseItemMapper.updateById(item);
        if (auditLogMapper != null) {
            final PurPurchaseAuditLog log = new PurPurchaseAuditLog();
            log.setId(IdWorker.getId()); log.setPurchaseId(item.getPurchaseId()); log.setAuditAction(3L);
            log.setBeforeStatus(item.getStatus()); log.setAfterStatus(item.getStatus());
            log.setAuditRemark(command.getReason()); log.setIdempotentKey(command.getIdempotentKey());
            auditLogMapper.insert(log);
        }
        publish("PURCHASE_SHORTAGE", item.getPurchaseNo(), command.getIdempotentKey(), command);
        return result(item.getId(), "SHORTAGE-" + command.getIdempotentKey(), 10L, command.getIdempotentKey());
    }

    @Override
    @Transactional
    public SupplierCommandResultDTO submitDelivery(final Long deliveryId, final String idempotentKey) {
        require(deliveryId, "送货单ID不能为空"); require(idempotentKey, "幂等键不能为空");
        final PurDeliveryOrder delivery = deliveryOrderMapper.selectById(deliveryId);
        if (delivery == null) throw new BusinessException(CommonErrorCode.NOT_FOUND, "送货单不存在");
        ensureScope(delivery.getSupplierId());
        if (java.util.Objects.equals(delivery.getIdempotentKey(), idempotentKey) && java.util.Objects.equals(delivery.getStatus(), 20L)) return result(delivery.getId(), delivery.getDeliveryNo(), 20L, idempotentKey);
        if (!java.util.Objects.equals(delivery.getStatus(), 10L)
                && !java.util.Objects.equals(delivery.getStatus(), 20L)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前送货单不可提交");
        }
        if (java.util.Objects.equals(delivery.getStatus(), 20L)
                && !java.util.Objects.equals(delivery.getIdempotentKey(), idempotentKey)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "送货单已提交，请勿重复提交");
        }
        delivery.setStatus(20L); delivery.setIdempotentKey(idempotentKey); deliveryOrderMapper.updateById(delivery);
        publishDeliverySubmitted(delivery, idempotentKey);
        return result(delivery.getId(), delivery.getDeliveryNo(), 20L, idempotentKey);
    }

    @Override
    @Transactional
    public SupplierCommandResultDTO applyInboundResult(final DeliveryInboundResultVO command) {
        return applyInboundResult(command, false);
    }

    @Override
    @Transactional
    public SupplierCommandResultDTO applyInboundResultFromWms(final DeliveryInboundResultVO command) {
        return applyInboundResult(command, true);
    }

    private SupplierCommandResultDTO applyInboundResult(final DeliveryInboundResultVO command, final boolean internal) {
        if (command == null || command.getDeliveryId() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "送货单ID不能为空");
        }
        require(command.getIdempotentKey(), "幂等键不能为空");
        final PurDeliveryOrder delivery = deliveryOrderMapper.selectByIdForUpdate(command.getDeliveryId());
        if (delivery == null) throw new BusinessException(CommonErrorCode.NOT_FOUND, "送货单不存在");
        if (!internal) ensureScope(delivery.getSupplierId());
        final PurPurchaseOrder purchase = purchaseOrderMapper.selectByIdForUpdate(delivery.getPurchaseId());
        if (purchase == null) throw new BusinessException(CommonErrorCode.NOT_FOUND, "关联采购单不存在");
        final PurPurchaseAuditLog existing = auditLogMapper.selectOne(new LambdaQueryWrapper<PurPurchaseAuditLog>()
                .eq(PurPurchaseAuditLog::getPurchaseId, purchase.getId())
                .eq(PurPurchaseAuditLog::getIdempotentKey, command.getIdempotentKey()));
        if (existing != null) {
            final Long recordedStatus = existing.getAfterStatus() == null
                    ? delivery.getStatus() : existing.getAfterStatus();
            return result(delivery.getId(), delivery.getDeliveryNo(), recordedStatus, command.getIdempotentKey());
        }
        if (!java.util.Objects.equals(delivery.getStatus(), 20L)
                && !java.util.Objects.equals(delivery.getStatus(), 30L)) {
            if (java.util.Objects.equals(delivery.getStatus(), 40L)) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "送货单已完成收货，请使用新的幂等键查询结果");
            }
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前送货单状态不能回写收货结果");
        }
        if (command.getItems() == null || command.getItems().isEmpty()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "收货明细不能为空");
        }
        final java.util.Set<Long> seen = new java.util.HashSet<>();
        for (final DeliveryInboundResultVO.Item source : command.getItems()) {
            if (source == null || source.getDeliveryItemId() == null || !seen.add(source.getDeliveryItemId())) {
                throw new BusinessException(CommonErrorCode.PARAM_ERROR, "收货明细重复或为空");
            }
            final long received = source.getReceivedQty() == null ? -1L : source.getReceivedQty();
            final long rejected = source.getRejectedQty() == null ? -1L : source.getRejectedQty();
            if (received < 0 || rejected < 0) throw new BusinessException(CommonErrorCode.PARAM_ERROR, "收货数量不能为负数");
            PurDeliveryItem deliveryItem = deliveryItemMapper.selectByIdForUpdate(source.getDeliveryItemId());
            if (deliveryItem == null) {
                deliveryItem = deliveryItemMapper.selectById(source.getDeliveryItemId());
            }
            if (deliveryItem == null || !java.util.Objects.equals(deliveryItem.getDeliveryId(), delivery.getId())) {
                throw new BusinessException(CommonErrorCode.FORBIDDEN, "收货明细不属于当前送货单");
            }
            final long delivered = deliveryItem.getDeliveryQty() == null ? 0L : deliveryItem.getDeliveryQty();
            final long oldDeliveryReceived = deliveryItem.getReceivedQty() == null ? 0L : deliveryItem.getReceivedQty();
            final long oldDeliveryRejected = deliveryItem.getDiffQty() == null ? 0L : deliveryItem.getDiffQty();
            if (oldDeliveryReceived + oldDeliveryRejected + received + rejected > delivered) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "实收和拒收数量不能超过送货数量");
            }
            deliveryItem.setReceivedQty(oldDeliveryReceived + received);
            deliveryItem.setDiffQty(oldDeliveryRejected + rejected);
            deliveryItemMapper.updateById(deliveryItem);
            PurPurchaseItem purchaseItem = purchaseItemMapper.selectByIdForUpdate(deliveryItem.getPurchaseItemId());
            if (purchaseItem == null) {
                purchaseItem = purchaseItemMapper.selectById(deliveryItem.getPurchaseItemId());
            }
            if (purchaseItem == null) throw new BusinessException(CommonErrorCode.NOT_FOUND, "关联采购明细不存在");
            final long oldReceived = purchaseItem.getReceivedQty() == null ? 0L : purchaseItem.getReceivedQty();
            final long oldRejected = purchaseItem.getRejectedQty() == null ? 0L : purchaseItem.getRejectedQty();
            final long planned = purchaseItem.getPurchaseQty() == null ? 0L : purchaseItem.getPurchaseQty();
            if (oldReceived + oldRejected + received + rejected > planned) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "累计收货数量不能超过采购确认数量");
            }
            purchaseItem.setReceivedQty(oldReceived + received);
            purchaseItem.setRejectedQty(oldRejected + rejected);
            purchaseItemMapper.updateById(purchaseItem);
        }
        final long before = delivery.getStatus() == null ? 0L : delivery.getStatus();
        final long after = allDeliveryItemsHandled(delivery.getId()) ? 40L : 30L;
        delivery.setStatus(after);
        delivery.setIdempotentKey(command.getIdempotentKey());
        deliveryOrderMapper.updateById(delivery);
        if (allPurchaseItemsHandled(purchase.getId())) {
            purchase.setPurchaseStatus(50L);
            purchaseOrderMapper.updateById(purchase);
        }
        final PurPurchaseAuditLog log = new PurPurchaseAuditLog();
        log.setId(IdWorker.getId());
        log.setPurchaseId(purchase.getId());
        log.setAuditAction(5L);
        log.setBeforeStatus(before);
        log.setAfterStatus(after);
        log.setAuditAccountId(currentAccountIdOrSystem());
        log.setAuditRemark("WMS 收货结果回写");
        log.setIdempotentKey(command.getIdempotentKey());
        auditLogMapper.insert(log);
        if (!internal) publish("INBOUND_RECEIVED", delivery.getDeliveryNo(), command.getIdempotentKey(), command);
        return result(delivery.getId(), delivery.getDeliveryNo(), after, command.getIdempotentKey());
    }

    private boolean allDeliveryItemsHandled(final Long deliveryId) {
        final java.util.List<PurDeliveryItem> items = deliveryItemMapper.selectList(
                new LambdaQueryWrapper<PurDeliveryItem>()
                        .eq(PurDeliveryItem::getDeliveryId, deliveryId)
                        .eq(PurDeliveryItem::getDeleted, 0L));
        return items != null && !items.isEmpty() && items.stream().allMatch(item ->
                quantity(item.getReceivedQty()) + quantity(item.getDiffQty()) == quantity(item.getDeliveryQty()));
    }

    private boolean allPurchaseItemsHandled(final Long purchaseId) {
        final java.util.List<PurPurchaseItem> items = purchaseItemMapper.selectList(
                new LambdaQueryWrapper<PurPurchaseItem>()
                        .eq(PurPurchaseItem::getPurchaseId, purchaseId)
                        .eq(PurPurchaseItem::getDeleted, 0L));
        return items != null && !items.isEmpty() && items.stream().allMatch(item ->
                quantity(item.getReceivedQty()) + quantity(item.getRejectedQty()) == quantity(item.getPurchaseQty()));
    }

    private long quantity(final Long value) {
        return value == null ? 0L : value;
    }

    private Long currentAccountIdOrSystem() {
        final DataScopeContext.DataScope scope = DataScopeContext.get();
        return scope == null || scope.getAccountId() == null ? 0L : scope.getAccountId();
    }

    private void ensureScope(Long supplierId) {
        final DataScopeContext.DataScope scope = DataScopeContext.get();
        if (supplierId == null || scope == null
                || (!scope.isAllPlatform() && !scope.getSupplierIds().contains(supplierId))) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "无权操作该供应商数据");
        }
    }
    private void require(String value, String message) { if (!StringUtils.hasText(value)) throw new BusinessException(CommonErrorCode.PARAM_ERROR, message); }
    private void require(Long value, String message) { if (value == null) throw new BusinessException(CommonErrorCode.PARAM_ERROR, message); }
    private SupplierCommandResultDTO result(Long id, String no, Long status, String key) { final SupplierCommandResultDTO r = new SupplierCommandResultDTO(); r.setId(id); r.setResultNo(no); r.setStatus(status); r.setIdempotentKey(key); return r; }
    private void publish(String type, String bizKey, String key, Object payload) {
        if (outboxPublisher == null) {
            throw new IllegalStateException("供应商写操作必须配置 OutboxPublisher");
        }
        outboxPublisher.enqueue(new EventEnvelope(UUID.randomUUID().toString(), UUID.randomUUID().toString(), bizKey + ":" + key, type, 1, LocalDateTime.now(), payload));
    }

    private void publishDeliverySubmitted(final PurDeliveryOrder delivery, final String idempotentKey) {
        final Map<String, Object> payload = new HashMap<>();
        payload.put("deliveryId", delivery.getId());
        payload.put("deliveryNo", delivery.getDeliveryNo());
        payload.put("purchaseId", delivery.getPurchaseId());
        payload.put("supplierId", delivery.getSupplierId());
        payload.put("warehouseId", delivery.getWarehouseId());
        final java.util.List<Map<String, Object>> items = new java.util.ArrayList<>();
        deliveryItemMapper.selectList(new LambdaQueryWrapper<PurDeliveryItem>()
                .eq(PurDeliveryItem::getDeliveryId, delivery.getId()))
                .forEach(item -> {
                    final Map<String, Object> value = new HashMap<>();
                    value.put("deliveryItemId", item.getId());
                    value.put("purchaseItemId", item.getPurchaseItemId());
                    value.put("skuId", item.getSkuId());
                    value.put("expectedQty", item.getDeliveryQty());
                    items.add(value);
                });
        if (items.isEmpty()) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "送货单没有商品明细，不能提交入库");
        }
        payload.put("items", items);
        publish("DELIVERY_SUBMITTED", delivery.getDeliveryNo(), idempotentKey, payload);
    }
}
