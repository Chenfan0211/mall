package com.mall.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.api.wms.dto.InventoryDTO;
import com.mall.api.wms.dto.InventoryLockDTO;
import com.mall.api.wms.dto.InventoryLogDTO;
import com.mall.api.wms.dto.InventoryLockResult;
import com.mall.api.wms.dto.StocktakeOrderDTO;
import com.mall.api.wms.vo.WmsInventoryQueryVO;
import com.mall.api.wms.vo.InventoryLockCommandVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.page.PageResult;
import com.mall.wms.convert.WmsConvert;
import com.mall.wms.entity.WmsInventory;
import com.mall.wms.entity.WmsInventoryLock;
import com.mall.wms.entity.WmsInventoryLog;
import com.mall.wms.entity.WmsStocktakeOrder;
import com.mall.wms.mapper.WmsInventoryLockMapper;
import com.mall.wms.mapper.WmsInventoryLogMapper;
import com.mall.wms.mapper.WmsInventoryMapper;
import com.mall.wms.mapper.WmsStocktakeOrderMapper;
import com.mall.wms.service.WmsInventoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.HashSet;
import java.util.Set;
import org.springframework.dao.DuplicateKeyException;

@Service
@Transactional(readOnly = true)
public class WmsInventoryServiceImpl extends WmsReadSupport implements WmsInventoryService {

    private static final long LOCKING = 10L;
    private static final long RELEASED = 20L;
    private static final long SOLD = 30L;
    private static final long BIZ_ORDER = 1L;

    private final WmsInventoryMapper inventoryMapper;
    private final WmsInventoryLockMapper inventoryLockMapper;
    private final WmsInventoryLogMapper inventoryLogMapper;
    private final WmsStocktakeOrderMapper stocktakeOrderMapper;
    private final WmsConvert wmsConvert;
    private final WmsSnapshotReadService snapshotReadService;

    public WmsInventoryServiceImpl(
            final WmsInventoryMapper inventoryMapper,
            final WmsInventoryLockMapper inventoryLockMapper,
            final WmsInventoryLogMapper inventoryLogMapper,
            final WmsStocktakeOrderMapper stocktakeOrderMapper,
            final WmsConvert wmsConvert,
            final WmsSnapshotReadService snapshotReadService) {
        this.inventoryMapper = inventoryMapper;
        this.inventoryLockMapper = inventoryLockMapper;
        this.inventoryLogMapper = inventoryLogMapper;
        this.stocktakeOrderMapper = stocktakeOrderMapper;
        this.wmsConvert = wmsConvert;
        this.snapshotReadService = snapshotReadService;
    }

    @Override
    public PageResult<InventoryDTO> pageInventories(final WmsInventoryQueryVO query) {
        final WmsInventoryQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsInventory> wrapper = new LambdaQueryWrapper<WmsInventory>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsInventory::getBatchNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getWarehouseId() != null, WmsInventory::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getZoneId() != null, WmsInventory::getZoneId, safeQuery.getZoneId())
                .eq(safeQuery.getLocationId() != null, WmsInventory::getLocationId, safeQuery.getLocationId())
                .eq(safeQuery.getSkuId() != null, WmsInventory::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getSupplierId() != null, WmsInventory::getSupplierId, safeQuery.getSupplierId())
                .eq(safeQuery.getInventoryStatus() != null, WmsInventory::getInventoryStatus,
                        safeQuery.getInventoryStatus())
                .orderByDesc(WmsInventory::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.INVENTORY,
                toPage(safeQuery, inventoryMapper, wrapper, wmsConvert::toInventoryDTO));
    }

    @Override
    public InventoryDTO getInventory(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.INVENTORY,
                getById(id, inventoryMapper, wmsConvert::toInventoryDTO, "Inventory"));
    }

    @Override
    public PageResult<InventoryLockDTO> pageInventoryLocks(final WmsInventoryQueryVO query) {
        final WmsInventoryQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsInventoryLock> wrapper = new LambdaQueryWrapper<WmsInventoryLock>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(WmsInventoryLock::getLockNo, safeQuery.getKeyword())
                        .or()
                        .like(WmsInventoryLock::getBizNo, safeQuery.getKeyword()))
                .eq(safeQuery.getWarehouseId() != null, WmsInventoryLock::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getSkuId() != null, WmsInventoryLock::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getBizType() != null, WmsInventoryLock::getBizType, safeQuery.getBizType())
                .eq(StringUtils.hasText(safeQuery.getBizNo()), WmsInventoryLock::getBizNo, safeQuery.getBizNo())
                .eq(safeQuery.getLockStatus() != null, WmsInventoryLock::getLockStatus,
                        safeQuery.getLockStatus())
                .orderByDesc(WmsInventoryLock::getId);
        return toPage(safeQuery, inventoryLockMapper, wrapper, wmsConvert::toInventoryLockDTO);
    }

    @Override
    public InventoryLockDTO getInventoryLock(final Long id) {
        return getById(id, inventoryLockMapper, wmsConvert::toInventoryLockDTO, "InventoryLock");
    }

    @Override
    public PageResult<InventoryLogDTO> pageInventoryLogs(final WmsInventoryQueryVO query) {
        final WmsInventoryQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsInventoryLog> wrapper = new LambdaQueryWrapper<WmsInventoryLog>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(WmsInventoryLog::getLogNo, safeQuery.getKeyword())
                        .or()
                        .like(WmsInventoryLog::getBizNo, safeQuery.getKeyword()))
                .eq(safeQuery.getWarehouseId() != null, WmsInventoryLog::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getZoneId() != null, WmsInventoryLog::getZoneId, safeQuery.getZoneId())
                .eq(safeQuery.getLocationId() != null, WmsInventoryLog::getLocationId,
                        safeQuery.getLocationId())
                .eq(safeQuery.getSkuId() != null, WmsInventoryLog::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getChangeType() != null, WmsInventoryLog::getChangeType,
                        safeQuery.getChangeType())
                .eq(StringUtils.hasText(safeQuery.getBizNo()), WmsInventoryLog::getBizNo, safeQuery.getBizNo())
                .orderByDesc(WmsInventoryLog::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.INVENTORY_LOG,
                toPage(safeQuery, inventoryLogMapper, wrapper, wmsConvert::toInventoryLogDTO));
    }

    @Override
    public InventoryLogDTO getInventoryLog(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.INVENTORY_LOG,
                getById(id, inventoryLogMapper, wmsConvert::toInventoryLogDTO, "InventoryLog"));
    }

    @Override
    public PageResult<StocktakeOrderDTO> pageStocktakeOrders(final WmsInventoryQueryVO query) {
        final WmsInventoryQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsStocktakeOrder> wrapper = new LambdaQueryWrapper<WmsStocktakeOrder>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsStocktakeOrder::getStocktakeNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getWarehouseId() != null, WmsStocktakeOrder::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getSkuId() != null, WmsStocktakeOrder::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getStatus() != null, WmsStocktakeOrder::getStatus, safeQuery.getStatus())
                .orderByDesc(WmsStocktakeOrder::getId);
        return toPage(safeQuery, stocktakeOrderMapper, wrapper, wmsConvert::toStocktakeOrderDTO);
    }

    @Override
    public StocktakeOrderDTO getStocktakeOrder(final Long id) {
        return getById(id, stocktakeOrderMapper, wmsConvert::toStocktakeOrderDTO, "StocktakeOrder");
    }

    @Override
    @Transactional
    public InventoryLockResult lock(final String bizNo, final List<InventoryLockCommandVO> items) {
        if (!StringUtils.hasText(bizNo) || items == null || items.isEmpty()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "业务编号和锁定明细不能为空");
        }
        final Set<Long> requestedSkus = new HashSet<>();
        final java.util.Map<Long, Long> requested = new java.util.LinkedHashMap<>();
        for (final InventoryLockCommandVO item : items) {
            if (item == null || item.getSkuId() == null || item.getSkuId() <= 0L
                    || item.getQuantity() == null || item.getQuantity() <= 0L) {
                throw new BusinessException(CommonErrorCode.PARAM_ERROR, "库存锁定数量必须大于0");
            }
            if (!requestedSkus.add(item.getSkuId())) {
                throw new BusinessException(CommonErrorCode.PARAM_ERROR,
                        "同一锁定请求不能重复包含 SKU: " + item.getSkuId());
            }
            requested.put(item.getSkuId(), item.getQuantity());
        }
        final List<WmsInventoryLock> existing = inventoryLockMapper.selectList(new LambdaQueryWrapper<WmsInventoryLock>()
                .eq(WmsInventoryLock::getBizNo, bizNo).eq(WmsInventoryLock::getBizType, BIZ_ORDER));
        if (!existing.isEmpty()) {
            if (existing.stream().anyMatch(lock -> Objects.equals(lock.getLockStatus(), RELEASED))) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "库存锁定已释放，不能重复锁定");
            }
            final java.util.Map<Long, Long> locked = new java.util.LinkedHashMap<>();
            for (final WmsInventoryLock row : existing) {
                locked.merge(row.getSkuId(), row.getLockQty(), Long::sum);
            }
            if (!locked.equals(requested)) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "订单库存锁定幂等参数冲突");
            }
            return InventoryLockResult.success(bizNo, existing.stream().map(wmsConvert::toInventoryLockDTO).toList());
        }
        final List<InventoryLockDTO> result = new ArrayList<>();
        for (final InventoryLockCommandVO item : items) {
            final WmsInventory inventory = inventoryMapper.selectAvailableForUpdate(item.getSkuId(), item.getQuantity());
            if (inventory == null || inventoryMapper.lockAvailable(inventory.getId(), item.getQuantity()) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "SKU库存不足: " + item.getSkuId());
            }
            final LocalDateTime now = LocalDateTime.now();
            final WmsInventoryLock lock = new WmsInventoryLock();
            lock.setId(IdWorker.getId());
            lock.setLockNo("LOCK-" + bizNo + "-" + item.getSkuId());
            lock.setWarehouseId(inventory.getWarehouseId());
            lock.setInventoryId(inventory.getId());
            lock.setSkuId(item.getSkuId());
            lock.setBizType(BIZ_ORDER);
            lock.setBizNo(bizNo);
            lock.setLockQty(item.getQuantity());
            lock.setReleaseQty(0L);
            lock.setLockStatus(LOCKING);
            lock.setCreateTime(now);
            lock.setUpdateTime(now);
            try {
                inventoryLockMapper.insert(lock);
            } catch (DuplicateKeyException duplicate) {
                // Another request with the same business key won the unique lock_no race.
                // Return its complete lock set so callers receive the original idempotent result.
                final List<WmsInventoryLock> concurrent = inventoryLockMapper.selectList(
                        new LambdaQueryWrapper<WmsInventoryLock>()
                                .eq(WmsInventoryLock::getBizNo, bizNo)
                                .eq(WmsInventoryLock::getBizType, BIZ_ORDER)
                                .eq(WmsInventoryLock::getDeleted, 0L));
                if (!concurrent.isEmpty()
                        && concurrent.stream().noneMatch(row -> Objects.equals(row.getLockStatus(), RELEASED))) {
                    return InventoryLockResult.success(bizNo, concurrent.stream().map(wmsConvert::toInventoryLockDTO).toList());
                }
                throw duplicate;
            }
            writeInventoryLog(lock, 10L, item.getQuantity(), "订单锁定库存");
            final InventoryLockDTO dto = wmsConvert.toInventoryLockDTO(lock);
            result.add(dto == null ? new InventoryLockDTO() : dto);
        }
        return InventoryLockResult.success(bizNo, result);
    }

    @Override
    @Transactional
    public void release(final String bizNo) {
        final List<WmsInventoryLock> locks = activeLocks(bizNo);
        releaseLocks(locks);
    }

    @Override
    @Transactional
    public int releaseOrphanLocks() {
        final List<WmsInventoryLock> locks = inventoryLockMapper.selectOrphanActiveForUpdate();
        releaseLocks(locks);
        return locks.size();
    }

    private void releaseLocks(final List<WmsInventoryLock> locks) {
        for (final WmsInventoryLock lock : locks) {
            if (inventoryMapper.releaseLocked(lock.getInventoryId(), lock.getLockQty()) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "库存释放失败: " + lock.getLockNo());
            }
            lock.setReleaseQty(lock.getLockQty());
            lock.setLockStatus(RELEASED);
            lock.setUpdateTime(LocalDateTime.now());
            inventoryLockMapper.updateById(lock);
            writeInventoryLog(lock, 20L, lock.getLockQty(), "订单取消释放库存");
        }
    }

    @Override
    @Transactional
    public void confirmSold(final String bizNo) {
        final List<WmsInventoryLock> locks = activeLocks(bizNo);
        for (final WmsInventoryLock lock : locks) {
            if (inventoryMapper.confirmSold(lock.getInventoryId(), lock.getLockQty()) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "库存扣减失败: " + lock.getLockNo());
            }
            lock.setLockStatus(SOLD);
            lock.setUpdateTime(LocalDateTime.now());
            inventoryLockMapper.updateById(lock);
            writeInventoryLog(lock, 30L, lock.getLockQty(), "支付成功确认售出");
        }
    }

    private List<WmsInventoryLock> activeLocks(final String bizNo) {
        if (!StringUtils.hasText(bizNo)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "业务编号不能为空");
        }
        return inventoryLockMapper.selectActiveByBizNoForUpdate(bizNo);
    }

    private void writeInventoryLog(final WmsInventoryLock lock, final Long changeType,
            final Long quantity, final String remark) {
        final WmsInventoryLog log = new WmsInventoryLog();
        log.setId(IdWorker.getId());
        log.setLogNo("WMS-INV-" + IdWorker.getIdStr());
        log.setWarehouseId(lock.getWarehouseId());
        log.setSkuId(lock.getSkuId());
        log.setChangeType(changeType);
        log.setChangeQty(quantity);
        log.setBizType("ORDER");
        log.setBizNo(lock.getBizNo());
        log.setRemark(remark);
        log.setCreateTime(LocalDateTime.now());
        log.setUpdateTime(log.getCreateTime());
        inventoryLogMapper.insert(log);
    }

    private WmsInventoryQueryVO safeQuery(final WmsInventoryQueryVO query) {
        return query == null ? new WmsInventoryQueryVO() : query;
    }
}
